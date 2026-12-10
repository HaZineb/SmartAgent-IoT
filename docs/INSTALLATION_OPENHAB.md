# openHAB setup and demonstration

Docker Compose runs Mosquitto and openHAB. The Java programs run on the host. Compose mounts named volumes for openHAB configuration, userdata, and add-ons.

## Restore a fresh instance

Run these commands from the repository root. Use a dedicated local demo instance. The supplied JSONDB files include the Items, expiry metadata, Things, links, and Main UI page. Copying them into an existing installation can replace configuration; back it up first.

1. Start the containers with `docker compose up -d`. Open `http://127.0.0.1:8080` once it is available. Complete the first-run setup if prompted. Install the **MQTT Binding** through the openHAB add-on interface.
2. Stop the openHAB service before copying the JSONDB files. In PowerShell:

   ```powershell
   docker compose stop openhab
   docker compose run --rm --no-deps --user 0 --entrypoint /bin/sh openhab -c 'mkdir -p /openhab/userdata/jsondb /openhab/conf/rules'

   $files = @(
       'org.openhab.core.items.Item.json',
       'org.openhab.core.items.Metadata.json',
       'org.openhab.core.thing.Thing.json',
       'org.openhab.core.thing.link.ItemChannelLink.json',
       'uicomponents_ui_page.json'
   )
   foreach ($file in $files) {
       docker compose cp "./docker/openhab-backup/$file" "openhab:/openhab/userdata/jsondb/$file"
       if ($LASTEXITCODE) { throw "Could not restore $file" }
   }
   docker compose cp ./docker/openhab-rules/batiment.rules openhab:/openhab/conf/rules/batiment.rules
   docker compose run --rm --no-deps --user 0 --entrypoint /bin/sh openhab -c 'chown 9001:9001 /openhab/userdata/jsondb/*.json /openhab/conf/rules/batiment.rules'
   docker compose start openhab
   ```

   On fresh volumes, the MQTT binding can also be installed from configuration. Skip the UI installation and run this command once after stopping openHAB and before restarting it:

   ```powershell
   docker compose run --rm --no-deps --user 0 --entrypoint /bin/sh openhab -c 'echo binding=mqtt >> /openhab/conf/services/addons.cfg'
   ```

   Wait for the binding download during startup.
3. Check that the broker Thing `mqtt:broker:mosquitto` comes online, and open the dashboard at `http://127.0.0.1:8080/page/smartagent_iot`. The MQTT broker is reached as `mosquitto:1883` inside Docker and `localhost:1883` from the host.

## Manual Java launch

From the repository root, run `mvn verify` first. Use a separate terminal for each of these commands and keep the processes running.

```text
java -cp agent-piece/target/agent-piece-1.0-SNAPSHOT.jar ca.udes.smartagent.agent.LanceurRegistre
java -cp agent-piece/target/agent-piece-1.0-SNAPSHOT-all.jar ca.udes.smartagent.agent.AgentPiece salleA tcp://localhost:1883
java -cp agent-piece/target/agent-piece-1.0-SNAPSHOT-all.jar ca.udes.smartagent.agent.AgentPiece salleB tcp://localhost:1883
java -cp agent-piece/target/agent-piece-1.0-SNAPSHOT-all.jar ca.udes.smartagent.agent.AgentPiece cuisine tcp://localhost:1883
java -cp coordinateur/target/coordinateur-1.0-SNAPSHOT-all.jar ca.udes.smartagent.coordinateur.CoordinateurBatiment localhost 10
java -cp sensor-simulator/target/sensor-simulator-1.0-SNAPSHOT-all.jar ca.udes.smartagent.simulator.SensorSimulator
```

Set `OPENHAB_URL=http://localhost:8080` in the coordinator's terminal before launch. In PowerShell, use `$env:OPENHAB_URL = 'http://localhost:8080'`. Add `OPENHAB_TOKEN` in the same environment if REST writes require authentication. The coordinator's arguments identify the RMI host and its polling interval in seconds.

The dashboard shows nine sensor readings, three thermostat controls, three agent status Items, and `Coordinateur_Decision`. During the default simulated outage, look for `UNDEF` on `Temperature_SalleA` and then for a fresh numerical reading when publishing resumes.
