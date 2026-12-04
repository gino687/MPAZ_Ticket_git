package cl.mpaz.usuarios;

import cl.mpaz.usuarios.Dtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

/** CRUD de usuarios. Leer: cualquier usuario con sesion. Crear, modificar, eliminar e importar: solo ADMINISTRADOR. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {
    private final UsuarioRepository repo;
    private final BCryptPasswordEncoder codificador;

    public UsuarioController(UsuarioRepository repo, BCryptPasswordEncoder codificador) {
        this.repo = repo; this.codificador = codificador;
    }

    @GetMapping
    public List<UsuarioDto> listar() {
        return repo.findAll(Sort.by("id")).stream().map(UsuarioDto::de).toList();
    }

    @GetMapping("/{id}")
    public UsuarioDto obtener(@PathVariable long id) {
        return repo.findById(id).map(UsuarioDto::de)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UsuarioDto crear(@RequestAttribute("sesion") Sesion s, @Valid @RequestBody UsuarioSolicitud r) {
        s.exigir(Rol.ADMINISTRADOR);
        if (r.clave() == null || r.clave().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave es obligatoria");
        }
        String login = r.usuario().trim().toLowerCase();
        if (repo.findByUsuario(login).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese nombre de usuario");
        }
        Usuario u = new Usuario(repo.siguienteId(), r.nombre().trim(), r.cargo(), r.rol(), login, codificador.encode(r.clave()));
        return UsuarioDto.de(repo.save(u));
    }

    @PutMapping("/{id}")
    @Transactional
    public UsuarioDto actualizar(@RequestAttribute("sesion") Sesion s, @PathVariable long id,
                                 @Valid @RequestBody UsuarioSolicitud r) {
        s.exigir(Rol.ADMINISTRADOR);
        Usuario u = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        String login = r.usuario().trim().toLowerCase();
        if (repo.findByUsuario(login).filter(x -> x.id != id).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese nombre de usuario");
        }
        u.nombre = r.nombre().trim();
        u.cargo = r.cargo() == null ? "" : r.cargo();
        u.rol = r.rol();
        u.usuario = login;
        if (r.clave() != null && !r.clave().isBlank()) u.claveHash = codificador.encode(r.clave());
        return UsuarioDto.de(repo.save(u));
    }

    /** Ojo: los tickets guardan solo el id del usuario; eliminar uno deja sus tickets apuntando a un id inexistente. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void eliminar(@RequestAttribute("sesion") Sesion s, @PathVariable long id) {
        s.exigir(Rol.ADMINISTRADOR);
        if (s.id() == id) throw new ResponseStatusException(HttpStatus.CONFLICT, "No puede eliminar su propia cuenta");
        if (!repo.existsById(id)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        repo.deleteById(id);
    }

    /**
     * Importa usuarios de la base local (Room) conservando su id. No sobrescribe: si el id o el nombre de usuario
     * ya existen, se omite. La clave original se guarda con hash.
     */
    @PostMapping("/importar")
    @Transactional
    public ResultadoImportacion importar(@RequestAttribute("sesion") Sesion s, @Valid @RequestBody List<UsuarioImportar> lista) {
        s.exigir(Rol.ADMINISTRADOR);
        int importados = 0, omitidos = 0;
        List<String> detalle = new ArrayList<>();
        for (UsuarioImportar i : lista) {
            String login = i.usuario().trim().toLowerCase();
            if (repo.existsById(i.id()) || repo.findByUsuario(login).isPresent()) {
                omitidos++;
                detalle.add("Omitido (ya existe): id " + i.id() + " / " + login);
                continue;
            }
            String clave = i.clave() == null ? "" : i.clave();
            String hash = clave.startsWith("$2") ? clave : codificador.encode(clave.isBlank() ? "cambiar-1234" : clave);
            repo.save(new Usuario(i.id(), i.nombre().trim(), i.cargo(), i.rol(), login, hash));
            importados++;
        }
        repo.ajustarSecuencia();
        return new ResultadoImportacion(importados, omitidos, detalle);
    }
}
