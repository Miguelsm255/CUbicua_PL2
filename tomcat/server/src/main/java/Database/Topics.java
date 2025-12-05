package Database;

/**
 * Clase que representa un tópico
 */
public class Topics {

    private String idTopic;
    private String value;

    // constructors
    /**
     * Constructor por defecto
     */
    public Topics() {
        this.idTopic = null;
        this.setValue(null);
    }

    /**
     * Constructor con parámetros
     * @param idTopic
     * Identificador del tópico
     * @param value
     * Valor del tópico
     */
    public Topics(String idTopic, String value) {
        this.idTopic = idTopic;
        this.setValue(value);
    }

    /**
     * Obtiene el identificador del tópico
     * @return
     * Identificador del tópico
     */
    public String getIdTopic() {
        return idTopic;
    }

    /**
     * Establece el identificador del tópico
     * @param idTopic
     * Identificador del tópico
     */
    public void setIdTopic(String idTopic) {
        this.idTopic = idTopic;
    }

    /**
     * Obtiene el valor del tópico
     * @return
     * Valor del tópico
     */
    public String getValue() {
        return value;
    }

    /**
     * Establece el valor del tópico
     * @param value
     * Valor del tópico
     */
    public void setValue(String value) {
        this.value = value;
    }

}
