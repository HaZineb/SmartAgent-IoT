# SmartAgent-IoT

SmartAgent-IoT simulates a three-room building to demonstrate how distributed Java agents, MQTT telemetry, and home automation work together. We built it as a **two-person academic project** in **October 2026** at **Université de Sherbrooke** for the **Distributed and Multi-Agent Systems** course (*Systèmes répartis et multi-agents*, IFT605 / IFT713).

## Architecture

```mermaid
flowchart LR
    subgraph Host["Host · Java 21"]
        Sim["Java simulator · 9 sensors in 3 rooms"]
        Agents["3 Java room agents"]
        Registry["RMI registry · 2199"]
        Coord["Building coordinator"]
    end
    subgraph Compose["Docker Compose"]
        Broker["Eclipse Mosquitto · MQTT"]
        OH["openHAB · Items, rules and dashboard"]
    end
    Sim -->|"Temperature, light and occupancy"| Broker
    Broker -->|"Room telemetry"| Agents
    Broker -->|"Sensor updates"| OH
    Agents -->|"Register and look up neighbors"| Registry
    Coord -->|"Look up room agents"| Registry
    Coord -->|"Read state and send setpoints via RMI"| Agents
    Agents -->|"Publish thermostat setpoints"| Broker
    OH -->|"Publish thermostat commands from rules"| Broker
    Broker -->|"Deliver thermostat commands"| Sim
    Coord -->|"REST updates for agent status and decisions"| OH
```

The simulator publishes nine measurements every five seconds across Room A (`salleA`), Room B (`salleB`), and the kitchen (`cuisine`). Mosquitto carries both telemetry and thermostat commands. openHAB subscribes through its MQTT binding, updates its Items, runs Rules DSL automations, and displays the dashboard.

The room agents subscribe to MQTT and expose their state through the shared `IAgentPiece` Java RMI interface. The coordinator reads that state for adjacent rooms. When their temperatures differ by more than **4°C**, it can send a new setpoint by calling the relevant agent. That agent publishes the command over MQTT. The coordinator sends agent availability and decision text to openHAB over REST.

The Java applications run on the host. Docker Compose runs only **Eclipse Mosquitto 2** and **openHAB 4.3.10**. The Java modules use Eclipse Paho for MQTT, Gson for JSON where needed, Maven for builds, and JUnit 5 for tests.

## Contributions

**My work** covered simulation, IoT communication, and automation. I developed the Java simulator for temperature, light, and occupancy across three rooms. I configured Docker Compose and Mosquitto, set up MQTT communication, integrated openHAB, and built the automation rules and monitoring dashboard.

**My teammate** developed the three room agents, the shared RMI interface, and the coordinator that compares temperatures and issues commands.

**Together** we defined communication contracts, integrated the components, tested operation and fault handling, wrote the report, and prepared the demonstration.

## openHAB dashboard

This screenshot was captured from a local run using only simulated data. It shows the three rooms' sensor readings and thermostat setpoints, the three agents' online status, and a coordinator decision.

![SmartAgent-IoT openHAB dashboard with nine sensor readings, thermostat controls, three online agents, and a coordinator decision](docs/images/openhab-smartagent-dashboard.png)

## Demo scenarios

| Scenario | Expected behavior |
| --- | --- |
| Normal operation | openHAB shows all nine sensor readings and the coordinator reports the agents' availability. A sufficiently large temperature gap can trigger a thermostat adjustment. |
| Simulated outage | The default demo stops only Room A's temperature publications from 20 to 60 seconds after the simulator starts. The other eight measurements continue. After 30 seconds without an update, openHAB marks the missing value as `UNDEF`. The room agent can still answer RMI calls and retains the last known value. |
| Recovery | Room A's temperature publications resume automatically. The dashboard replaces `UNDEF` with the next measurement. |
| Automation | When a room becomes unoccupied, openHAB commands its thermostat to 18°C. A reading above 30°C triggers a warning in the openHAB log. The simulator's normal 18–28°C range keeps it below that alert threshold. |

## Run locally

1. Install **JDK 21**, **Maven** and **Docker with Compose**. From the repository root, run `mvn verify` and `docker compose up -d`.
2. For a new openHAB instance, follow the [setup and restore guide](docs/INSTALLATION_OPENHAB.md). It explains how to load the dashboard, MQTT Things, Items, links and rules into the Docker volumes.
3. On Windows, run `demarrer-demo.bat` from the root after setup. It starts the registry, room agents, coordinator and simulator using the JARs produced by Maven. The [setup guide](docs/INSTALLATION_OPENHAB.md#manual-java-launch) also gives the individual Java commands.
4. Open the [local dashboard](http://127.0.0.1:8080/page/smartagent_iot). For the default fault scenario, watch **Salle A – Température** through the first minute. Close the Java processes when finished. `docker compose stop` stops the containers and retains the configuration volumes.

### Repository layout

| Directory | Contents |
| --- | --- |
| [sensor-simulator/](sensor-simulator/) | Java simulator and its portfolio-maintenance tests |
| [agent-piece/](agent-piece/) | Room agents, RMI registry, shared interface and agent tests |
| [coordinateur/](coordinateur/) | Building coordinator, balancing policy, REST client and tests |
| [docker/](docker/) | Mosquitto configuration, openHAB JSONDB backup and automation rules |
| [docs/](docs/) | Setup instructions, communication contracts and dashboard image |

### Verification

`mvn verify` builds all three modules and runs the tests. The original project includes **25 tests** for the room agents and coordinator. **Four simulator tests were added in December 2026** as portfolio maintenance. They cover the outage window, isolation of the affected room, thermostat step behavior, and temperature bounds. The original simulation and coordination algorithms are preserved.

### Local security

The demo publishes MQTT and openHAB to host loopback on ports `1883` and `8080`. Mosquitto allows anonymous clients over plaintext MQTT, including clients on its Docker network. Use it on a trusted local machine and network. A shared deployment would require authenticated MQTT clients, topic-level permissions, TLS and restricted access to REST and RMI. If your openHAB instance requires authentication for REST writes, set `OPENHAB_TOKEN` in the shell that starts the coordinator and keep it out of version control.
