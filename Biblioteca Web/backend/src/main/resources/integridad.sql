-- NOT VALID protege las escrituras nuevas sin modificar ni eliminar datos antiguos.
ALTER TABLE personas ADD CONSTRAINT persona_nombre_no_vacio CHECK (nombre ~ '[^[:space:]]') NOT VALID;
ALTER TABLE usuarios ADD CONSTRAINT usuario_login_no_vacio CHECK (login ~ '[^[:space:]]') NOT VALID;
ALTER TABLE usuarios ADD CONSTRAINT usuario_clave_no_vacia CHECK (passwd ~ '[^[:space:]]') NOT VALID;
ALTER TABLE datos ADD CONSTRAINT ci_longitud CHECK (ci BETWEEN 1000000 AND 99999999) NOT VALID;
ALTER TABLE telefonos ADD CONSTRAINT telefono_ocho_digitos CHECK (numero ~ '^[0-9]{8}$') NOT VALID;
ALTER TABLE areas ADD CONSTRAINT area_nombre_no_vacio CHECK (nombre ~ '[^[:space:]]') NOT VALID;
ALTER TABLE editoriales ADD CONSTRAINT editorial_nombre_no_vacio CHECK (nombre ~ '[^[:space:]]') NOT VALID;
ALTER TABLE tipos ADD CONSTRAINT tipo_nombre_no_vacio CHECK (nombre ~ '[^[:space:]]') NOT VALID;
ALTER TABLE textos ADD CONSTRAINT texto_titulo_no_vacio CHECK (titulo ~ '[^[:space:]]') NOT VALID;
ALTER TABLE roles ADD CONSTRAINT rol_nombre_no_vacio CHECK (nombre ~ '[^[:space:]]') NOT VALID;
ALTER TABLE menus ADD CONSTRAINT menu_nombre_no_vacio CHECK (nombre ~ '[^[:space:]]') NOT VALID;
ALTER TABLE procesos ADD CONSTRAINT proceso_nombre_enlace_no_vacios CHECK (nombre ~ '[^[:space:]]' AND enlace ~ '[^[:space:]]') NOT VALID;

-- Un cambio de estado por sí solo no debe exigir completar un autor de una versión anterior.
CREATE FUNCTION validar_autor_entrada() RETURNS trigger LANGUAGE plpgsql AS '
BEGIN
    IF NEW.genero IS NULL OR NEW.nombre !~ ''[^[:space:]]'' OR
       NOT (coalesce(NEW.ap, '''') ~ ''[^[:space:]]'' OR coalesce(NEW.am, '''') ~ ''[^[:space:]]'') THEN
        RAISE EXCEPTION ''El autor requiere nombre, al menos un apellido y género.'' USING ERRCODE = ''23514'';
    END IF;
    IF EXISTS (SELECT 1 FROM (VALUES (NEW.nombre),(NEW.ap),(NEW.am)) campo(valor)
               WHERE valor IS NOT NULL AND regexp_count(normalize(valor) COLLATE pg_catalog.pg_c_utf8, ''[[:alpha:]]'') < 3) THEN
        RAISE EXCEPTION ''El nombre y cada apellido registrado requieren al menos 3 letras.'' USING ERRCODE = ''23514'';
    END IF;
    RETURN NEW;
END';
CREATE TRIGGER autor_datos_obligatorios BEFORE INSERT OR UPDATE OF nombre,ap,am,genero ON autores
FOR EACH ROW EXECUTE FUNCTION validar_autor_entrada();
