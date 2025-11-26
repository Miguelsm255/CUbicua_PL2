FROM tomcat:latest

RUN rm -rf webapps
RUN mv webapps.dist webapps

EXPOSE 8080

CMD ["catalina.sh", "run"]