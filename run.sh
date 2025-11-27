docker container stop tomcat
docker container stop mosquitto
docker container stop postgres

docker container rm tomcat
docker container rm mosquitto
docker container rm postgres

docker network rm red

docker image rm tomcat_image
docker image rm mosquitto_image
docker image rm postgres_image

docker build -t tomcat_image .
docker build -t mosquitto_image ./mosquitto
docker build -t postgres_image ./postgres

docker network create red

docker container create -p8080:8080 --network red --name tomcat tomcat_image
docker container create -p1883:1883 --network red --name mosquitto mosquitto_image
docker container create -p5432:5432 --network red --name postgres -e POSTGRES_PASSWORD=postgres postgres_image

docker container start tomcat
docker container start mosquitto
docker container start postgres