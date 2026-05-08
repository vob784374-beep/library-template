@echo off
cd /d %~dp0
maven/bin/mvn.cmd spring-boot:run -Dspring-boot.run.profiles=production
