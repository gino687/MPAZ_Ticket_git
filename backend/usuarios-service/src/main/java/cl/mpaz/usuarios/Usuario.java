package cl.mpaz.usuarios;

import jakarta.persistence.*;

/** Tabla usuarios. El id se asigna desde la secuencia (o se conserva el original al migrar). */
@Entity
@Table(name = "usuarios", schema = "usuarios")
public class Usuario {
    @Id
    public Long id;
    public String nombre;
    public String cargo;
    @Enumerated(EnumType.STRING)
    public Rol rol;
    public String usuario;
    @Column(name = "clave_hash")
    public String claveHash;

    protected Usuario() {}

    public Usuario(Long id, String nombre, String cargo, Rol rol, String usuario, String claveHash) {
        this.id = id; this.nombre = nombre; this.cargo = cargo == null ? "" : cargo;
        this.rol = rol; this.usuario = usuario; this.claveHash = claveHash;
    }
}
