# Cloud Load Balancer and Distributed File Service

A simulated cloud file service in Java. A JavaFX desktop app lets users store and share files, a load balancer sends file requests to healthy storage nodes, and a host manager starts or stops Docker containers when the load changes.

Built for the Advanced Software Engineering module of my MSc Computer Science at Nottingham Trent University (January 2026).

## Features

- **Scheduling:** FCFS, round robin and priority schedulers behind one `Scheduler` interface. The load balancer uses the priority scheduler.
- **Ageing:** a waiting request gains priority every second, to reduce starvation.
- **Concurrency control:** a fair semaphore limits how many file requests run at the same time.
- **Health checks:** storage nodes send heartbeats, and only nodes seen in the last 10 seconds receive requests.
- **Scaling:** the load balancer publishes scale-up and scale-down messages over MQTT, and the host manager starts or stops containers.
- **File storage:** files are split into 1 MB chunks, encrypted with AES-GCM, checked with CRC32 and spread across storage containers.
- **Offline support:** local SQLite cache that syncs with MySQL and records conflicts.
- **Users:** login, admin and standard roles, PBKDF2 password hashing, file sharing and an audit log.

## Built with

Java 11, JavaFX, MySQL, SQLite, MQTT (Eclipse Paho and Mosquitto), Docker Compose, JUnit 5, Maven.

## Structure

| Package | Purpose |
|---|---|
| `loadbalancer` | Schedulers, health registry and request routing |
| `partition` | Chunking, encryption and checksums |
| `sync` | SQLite to MySQL sync and conflict records |
| `mqtt`, `storage` | Messaging and heartbeats |
| `host-manager` | Separate module that controls the containers |

## Run it

1. Copy `.env.example` to `.env` and choose your own values.
2. Start MySQL, MQTT and the storage containers with `docker compose up -d`.
3. Set the same values as environment variables, then start the app with `mvn javafx:run`.

The first start creates a demo `admin` account. Change its password straight away.

## Known limits

- It is a simulation: the load balancer uses a short delay in place of real file work.
- Host names and ports are set for local Docker use.
- Some tests need MySQL and MQTT to be running.
