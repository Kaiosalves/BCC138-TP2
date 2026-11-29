package ecommerce.modelo.pedido;

/** Situações possíveis de um pedido. */
public enum StatusPedido {
    AGUARDANDO_PAGAMENTO,
    PAGO,
    ENVIADO,
    ENTREGUE,
    CANCELADO;

    /** @return true se um pedido neste status ainda pode ser cancelado (antes do envio). */
    public boolean permiteCancelamento() {
        return this == AGUARDANDO_PAGAMENTO || this == PAGO;
    }
}
