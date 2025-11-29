FROM tomcat:latest

#RUN rm -rf webapps
#RUN mv webapps.dist webapps

#COPY tomcat-users.xml /usr/local/tomcat/conf/tomcat-users.xml

RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

COPY ./dependencies/postgresql-42.7.3.jar /usr/local/tomcat/lib/postgresql-42.7.3.jar
#COPY context.xml /usr/local/tomcat/conf/context.xml
#COPY server/target/serverUbicua.war /usr/local/tomcat/webapps/

EXPOSE 8080

CMD ["catalina.sh", "run"]