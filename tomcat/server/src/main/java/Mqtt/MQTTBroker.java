package mqtt;

/**
 * Clase que contiene la configuración del broker MQTT
 */
public class MQTTBroker {

    private static int qos = 2;
    private static final String broker = "tcp://mosquitto:1883";
    private static final String clientId = "tomcatServer";
    private static final String username = "";
    private static final String password = "";
    
    /**
     * Constructor por defecto
     */
    public MQTTBroker() {
    }

    /**
     * Obtiene la calidad de servicio (QoS)
     * @return
     * QoS
     */
    public static int getQos() {
        return qos;
    }

    /**
     * Obtiene la dirección del broker
     * @return
     * Dirección del broker
     */
    public static String getBroker() {
        return broker;
    }

    /**
     * Obtiene el identificador del cliente
     * @return
     * Identificador del cliente
     */
    public static String getClientId() {
        return clientId;
    }

    /**
     * Obtiene el nombre de usuario
     * @return
     * Nombre de usuario
     */
    public static String getUsername() {
        return username;
    }

    /**
     * Obtiene la contraseña
     * @return
     * Contraseña
     */
    public static String getPassword() {
        return password;
    }
    
    /**
     * Obtiene el identificador del cliente suscriptor
     * @return
     * Identificador del cliente suscriptor
     */
    public static String getSubscriberClientId() {
        return clientId + "-subscriber";
    }

    /**
     * Obtiene el identificador del cliente publicador
     * @return
     * Identificador del cliente publicador
     */
    public static String getPublisherClientId() {
        return clientId + "-publisher";
    }
}
