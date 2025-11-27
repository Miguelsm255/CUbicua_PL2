FROM tomcat:latest

#RUN rm -rf webapps
#RUN mv webapps.dist webapps

#COPY tomcat-users.xml /usr/local/tomcat/conf/tomcat-users.xml
COPY server/target/serverUbicua.war /usr/local/tomcat/webapps/

EXPOSE 8080

CMD ["catalina.sh", "run"]