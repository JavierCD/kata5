FROM ubuntu:latest
LABEL authors="javier"

ENTRYPOINT ["top", "-b"]