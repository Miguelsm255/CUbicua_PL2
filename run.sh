docker container stop tomcat
docker container stop mosquitto

docker container rm tomcat
docker container rm mosquitto

docker image rm tomcat_image
docker image rm mosquitto_image

docker build -t tomcat_image ./tomcat
docker build -t mosquitto_image ./mosquitto

docker container create -p 8080:8080 --name tomcat tomcat_image
docker container create -p 1883:1883 --name mosquitto mosquitto_image

docker container start tomcat
docker container start mosquitto
