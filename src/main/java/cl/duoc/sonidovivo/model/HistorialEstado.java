package cl.duoc.sonidovivo.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Tabla "historial_estado_pedido": cada cambio de estado de un pedido, con fecha y rol de quien lo hizo.
// Permite al cliente seguir su pedido (En preparación → Enviado → Entregado).
@Entity
@Table(name = "historial_estado_pedido")
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_historial")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pedido", nullable = false, foreignKey = @ForeignKey(name = "fk_historial_pedido"))
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_estado", nullable = false, foreignKey = @ForeignKey(name = "fk_historial_estado"))
    private Estado estado;

    @Column(nullable = false)
    private LocalDateTime fecha;

    // Rol de quien hizo el cambio (Cliente, Vendedor o Administrador); no se guarda el correo para no exponerlo.
    @Column(nullable = false, length = 20)
    private String responsable;

    protected HistorialEstado() { }

    public HistorialEstado(Pedido pedido, Estado estado, LocalDateTime fecha, String responsable) {
        this.pedido = pedido;
        this.estado = estado;
        this.fecha = fecha;
        this.responsable = responsable;
    }

    public Long getId() { return id; }
    public Pedido getPedido() { return pedido; }
    public EstadoPedido getEstado() { return EstadoPedido.desdeTexto(estado.getNombre()); }
    public LocalDateTime getFecha() { return fecha; }
    public String getResponsable() { return responsable; }
}
