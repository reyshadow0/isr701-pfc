package ec.edu.uteq.presus.avisos.aviso;

/** De dónde salió el aviso: de un evento de RabbitMQ o de POST /notifications. */
public enum Origen {
    EVENTO, MANUAL
}
