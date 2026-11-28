-- Se aplica una vez. Conserva los duplicados anteriores, pero impide crear más.
CREATE FUNCTION biblioteca_clave(valor text) RETURNS text
LANGUAGE sql IMMUTABLE PARALLEL SAFE AS '
    SELECT lower(btrim(regexp_replace(normalize(coalesce(valor, '''')) COLLATE pg_catalog.pg_c_utf8,
                                      ''[[:space:]]+'', '' '', ''g'')))
';

CREATE FUNCTION validar_catalogo_duplicado() RETURNS trigger
LANGUAGE plpgsql VOLATILE AS '
DECLARE
    clave text;
    anterior text;
    expresion text;
    repetido boolean;
BEGIN
    IF TG_TABLE_NAME = ''autores'' THEN
        clave := biblioteca_clave(concat_ws('' '', NEW.nombre, NEW.ap, NEW.am));
        expresion := ''biblioteca_clave(concat_ws('''' '''', nombre, ap, am))'';
        IF TG_OP = ''UPDATE'' THEN
            anterior := biblioteca_clave(concat_ws('' '', OLD.nombre, OLD.ap, OLD.am));
        END IF;
    ELSE
        clave := biblioteca_clave(NEW.nombre);
        expresion := ''biblioteca_clave(nombre)'';
        IF TG_OP = ''UPDATE'' THEN anterior := biblioteca_clave(OLD.nombre); END IF;
    END IF;
    IF TG_OP = ''UPDATE'' AND clave = anterior THEN RETURN NEW; END IF;

    -- Serializa las escrituras de la misma identidad antes de consultar las coincidencias.
    PERFORM pg_advisory_xact_lock(hashtextextended(TG_TABLE_SCHEMA || ''.'' || TG_TABLE_NAME || '':'' || clave, 19208));
    EXECUTE format(''SELECT EXISTS (SELECT 1 FROM %I.%I WHERE %s = $1 AND %I <> $2)'',
                   TG_TABLE_SCHEMA, TG_TABLE_NAME, expresion, TG_ARGV[0])
        INTO repetido USING clave, (to_jsonb(NEW)->>TG_ARGV[0])::bigint;
    IF repetido THEN
        RAISE EXCEPTION USING ERRCODE = ''23505'', MESSAGE = ''BIBLIOTECA_DUPLICADO_'' || upper(TG_TABLE_NAME);
    END IF;
    RETURN NEW;
END';

CREATE TRIGGER area_no_duplicada BEFORE INSERT OR UPDATE OF nombre ON areas
FOR EACH ROW EXECUTE FUNCTION validar_catalogo_duplicado('coda');
CREATE TRIGGER editorial_no_duplicada BEFORE INSERT OR UPDATE OF nombre ON editoriales
FOR EACH ROW EXECUTE FUNCTION validar_catalogo_duplicado('code');
CREATE TRIGGER tipo_no_duplicado BEFORE INSERT OR UPDATE OF nombre ON tipos
FOR EACH ROW EXECUTE FUNCTION validar_catalogo_duplicado('codtipo');
CREATE TRIGGER rol_no_duplicado BEFORE INSERT OR UPDATE OF nombre ON roles
FOR EACH ROW EXECUTE FUNCTION validar_catalogo_duplicado('codr');
CREATE TRIGGER menu_no_duplicado BEFORE INSERT OR UPDATE OF nombre ON menus
FOR EACH ROW EXECUTE FUNCTION validar_catalogo_duplicado('codm');
CREATE TRIGGER autor_no_duplicado BEFORE INSERT OR UPDATE OF nombre,ap,am ON autores
FOR EACH ROW EXECUTE FUNCTION validar_catalogo_duplicado('coda');

CREATE FUNCTION validar_texto_duplicado() RETURNS trigger
LANGUAGE plpgsql VOLATILE AS '
DECLARE
    ficha record;
BEGIN
    IF TG_TABLE_NAME = ''textos'' AND TG_OP = ''UPDATE'' THEN
        IF biblioteca_clave(NEW.titulo) = biblioteca_clave(OLD.titulo)
           AND NEW.code = OLD.code AND NEW.edicion IS NOT DISTINCT FROM OLD.edicion THEN
            RETURN NULL;
        END IF;
    END IF;
    -- Al confirmar, TEXTOS y TIPOTEX ya contienen la ficha final.
    PERFORM pg_advisory_xact_lock(19208, 1011);
    SELECT t.codt, biblioteca_clave(t.titulo) AS titulo, t.code, t.edicion, tt.codtipo
      INTO ficha FROM textos t JOIN tipotex tt ON tt.codt=t.codt WHERE t.codt=NEW.codt;
    IF NOT FOUND THEN RETURN NULL; END IF;
    IF EXISTS (SELECT 1 FROM textos t JOIN tipotex tt ON tt.codt=t.codt
               WHERE t.codt<>ficha.codt AND biblioteca_clave(t.titulo)=ficha.titulo
                 AND t.code=ficha.code AND t.edicion IS NOT DISTINCT FROM ficha.edicion
                 AND tt.codtipo=ficha.codtipo) THEN
        RAISE EXCEPTION USING ERRCODE = ''23505'', MESSAGE = ''BIBLIOTECA_DUPLICADO_TEXTOS'';
    END IF;
    RETURN NULL;
END';

CREATE CONSTRAINT TRIGGER texto_ficha_no_duplicada
AFTER INSERT OR UPDATE ON textos DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION validar_texto_duplicado();
CREATE CONSTRAINT TRIGGER tipotex_ficha_no_duplicada
AFTER INSERT OR UPDATE ON tipotex DEFERRABLE INITIALLY DEFERRED
FOR EACH ROW EXECUTE FUNCTION validar_texto_duplicado();
