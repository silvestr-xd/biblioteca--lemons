package bo.edu.biblioteca.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class InicializarDatos {
    private final JdbcTemplate db;
    private final PasswordEncoder encoder;
    public InicializarDatos(JdbcTemplate db,PasswordEncoder encoder) {this.db=db;this.encoder=encoder;}
    @Transactional
    public void ejecutar(String initialPassword) {
        if (initialPassword!=null && !initialPassword.isBlank() && db.queryForObject("select count(*) from usuarios",Integer.class)==0) {
            if(initialPassword.length()<12 || initialPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
                throw new IllegalArgumentException("La contraseña inicial requiere al menos 12 caracteres y máximo 72 bytes");
            Long person=db.queryForObject("insert into personas(nombre,genero,tipoper) values('Bibliotecario','M','A') returning codper",Long.class);
            db.update("insert into usuarios(login,passwd,nombre,estado,codper) values('bibliotecario',?,'Bibliotecario',1,?)",encoder.encode(initialPassword),person);
        }
        for(var u:db.queryForList("select login,nombre from usuarios where codper is null")) {
            String name=u.get("nombre").toString();
            Long person=db.queryForObject("insert into personas(nombre,genero,tipoper) values(?,'M',?) returning codper",Long.class,
                    name.substring(0,Math.min(name.length(),60)),"bibliotecario".equals(u.get("login"))?"A":"P");
            db.update("update usuarios set codper=? where login=?",person,u.get("login"));
        }
        db.execute("alter table usuarios alter column codper set not null");
        if(db.queryForObject("select count(*) from biblioteca_migraciones where nombre='presentacion2_navegacion'",Integer.class)>0) return;
        long admin=role("ADMINISTRADOR"), lector=role("LECTOR");
        long seguridad=menu("Seguridad"),catalogo=menu("Catálogo"),circulacion=menu("Circulación"),consulta=menu("Consultas");
        process(seguridad,4,"Gestión usuarios");process(seguridad,15,"Gestión roles");process(seguridad,16,"Gestión menús");
        process(seguridad,17,"Asignar procesos a un menú");process(seguridad,18,"Asignar menús a un rol");process(seguridad,19,"Asignar roles a un usuario");
        process(catalogo,6,"Gestión áreas");process(catalogo,7,"Gestión editoriales");process(catalogo,8,"Gestión de tipos");
        process(catalogo,9,"Gestión autores");process(catalogo,10,"Gestión textos");process(catalogo,11,"Gestión de ejemplares");
        process(circulacion,12,"Préstamos de ejemplares");process(circulacion,13,"Gestión devoluciones");process(circulacion,14,"Anulación de devoluciones");
        process(consulta,20,"Búsquedas de ejemplares digitales");
        for(long m:new long[]{seguridad,catalogo,circulacion,consulta})db.update("insert into rolme(codr,codm) values(?,?) on conflict do nothing",admin,m);
        db.update("insert into rolme(codr,codm) values(?,?) on conflict do nothing",lector,consulta);
        for(String login:db.queryForList("select login from usuarios",String.class)) {
            if("bibliotecario".equals(login)) {
                db.update("insert into rolusu(codr,login) values(?,?) on conflict do nothing",admin,login);
                db.update("insert into rolusu(codr,login) values(?,?) on conflict do nothing",lector,login);
            } else if(db.queryForObject("select count(*) from rolusu where login=?",Integer.class,login)==0)
                db.update("insert into rolusu(codr,login) values(?,?) on conflict do nothing",lector,login);
        }
        // Recupera las cédulas numéricas de la versión antigua sin inventar las faltantes.
        if(db.queryForObject("select count(*) from information_schema.columns where table_schema=current_schema() and table_name='personas' and column_name='ci'",Integer.class)>0)
            db.update("insert into datos(ci,codper) select ci::bigint,codper from personas where ci ~ '^[0-9]{1,18}$' on conflict do nothing");
        db.update("insert into biblioteca_migraciones(nombre) values('presentacion2_navegacion')");
    }
    private long role(String name) {
        db.update("insert into roles(nombre) select ? where not exists(select 1 from roles where lower(nombre)=lower(?))",name,name);
        return db.queryForObject("select codr from roles where lower(nombre)=lower(?)",Long.class,name);
    }
    @Transactional
    public void aplicarIntegridad() {
        if(db.update("insert into biblioteca_migraciones(nombre) values('rol_inicial_por_id') on conflict do nothing")==1)
            db.update("update roles set por_defecto=true where lower(nombre)='lector'");
        aplicarScript("integridad_entradas_b11_v1", "integridad.sql");
        aplicarScript("duplicados_catalogos_textos_v1", "duplicados.sql");
    }
    private void aplicarScript(String migracion,String archivo) {
        if(db.update("insert into biblioteca_migraciones(nombre) values(?) on conflict do nothing",migracion)==0)return;
        db.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) conexion -> {
            org.springframework.jdbc.datasource.init.ScriptUtils.executeSqlScript(conexion,
                    new org.springframework.core.io.ClassPathResource(archivo));
            return null;
        });
    }
    private long menu(String name) {
        db.update("insert into menus(nombre) select ? where not exists(select 1 from menus where nombre=?)",name,name);
        return db.queryForObject("select min(codm) from menus where nombre=?",Long.class,name);
    }
    private void process(long menu,int id,String name) {
        db.update("insert into procesos(codp,nombre,enlace) values(?,?,?) on conflict do nothing",id,name,"/procesos/"+id);
        db.update("insert into mepro(codm,codp) values(?,?) on conflict do nothing",menu,id);
    }
}
