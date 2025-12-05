package mqtt;

import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import Database.Topics;
import logic.Log;

/**
 * Clase encargada de suscribirse a tópicos y recibir mensajes MQTT
 */
public class MQTTSuscriber implements MqttCallback {

    private MqttClient client;
    private String brokerUrl;
    private String clientId;
    private String username;
    private String password;

    /**
     * Constructor de la clase
     * @param broker
     * Configuración del broker
     */
    public MQTTSuscriber(MQTTBroker broker) {
        this.brokerUrl = broker.getBroker();
        this.clientId = broker.getClientId();
        this.username = broker.getUsername();
        this.password = broker.getPassword();
    }

    /**
     * Se suscribe a un tópico
     * @param topic
     * Tópico al que suscribirse
     */
    public void subscribeTopic(String topic) {
        try {
            MemoryPersistence persistence = new MemoryPersistence();
            client = new MqttClient(brokerUrl, MQTTBroker.getSubscriberClientId(), persistence);

            MqttConnectOptions connOpts = new MqttConnectOptions();
            connOpts.setUserName(username);
            connOpts.setPassword(password.toCharArray());
            connOpts.setCleanSession(false); // Para mantener la suscripción
            connOpts.setAutomaticReconnect(true); // Reconexión automática
            connOpts.setConnectionTimeout(10);

            client.setCallback(this);
            client.connect(connOpts);

            client.subscribe(topic, 1); // QoS 1 para asegurarse de recibir
            Log.logmqtt.info("Subscribed to {}", topic);

        } catch (MqttException e) {
            Log.logmqtt.error("Error subscribing to topic: {}", e);
        }
    }

    @Override
    /**
     * Método llamado cuando se pierde la conexión
     * @param cause
     * Causa de la pérdida de conexión
     */
    public void connectionLost(Throwable cause) {
        Log.logmqtt.warn("MQTT Connection lost, cause: {}", cause.getMessage());
    }

    @Override
    /**
     * Método llamado cuando llega un mensaje
     * @param topic
     * Tópico del mensaje
     * @param message
     * Mensaje recibido
     */
    public void messageArrived(String topic, MqttMessage message) {
        // Si el mensaje viene de un topic de actuador ("tomcat_message"), lo ignoramos.
        if (topic.endsWith("tomcat_message")) {
            return;
        }

        String payload = message.toString();
        Log.logmqtt.info("Message received on topic {}: {}", topic, payload);
        
        // Llamamos a la lógica para guardar el mensaje en la BBDD
        logic.Logic.saveMessage(payload);
    }

    @Override
    /**
     * ES: Método llamado cuando se completa la entrega de un mensaje
     * EN: Method called when message delivery is complete
     * @param token
     * ES: Token de entrega
     * EN: Delivery token
     */
    public void deliveryComplete(IMqttDeliveryToken token) {
    }
}
