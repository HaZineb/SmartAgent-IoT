@echo off
setlocal
cd /d "%~dp0"
title SmartAgent-IoT - Demarrage de la demo

for %%J in (agent-piece coordinateur sensor-simulator) do (
  if not exist "%%J\target\%%J-1.0-SNAPSHOT-all.jar" (
    echo ERREUR : lancez mvn verify depuis la racine avant la demonstration.
    exit /b 1
  )
)

echo [1/6] Demarrage de Mosquitto et openHAB...
docker compose up -d
if errorlevel 1 (
  echo ERREUR : Docker Compose n'a pas demarre. Verifiez Docker Desktop.
  pause
  exit /b 1
)

echo Attente initiale des services (20 secondes)...
timeout /t 20 /nobreak >nul

echo [2/6] Registre RMI...
start "Registre RMI" /D "%~dp0agent-piece" cmd /k "java -cp target\agent-piece-1.0-SNAPSHOT.jar ca.udes.smartagent.agent.LanceurRegistre"
timeout /t 3 /nobreak >nul

echo [3/6] Agents des trois pieces...
start "Agent Salle A" /D "%~dp0agent-piece" cmd /k "java -cp target\agent-piece-1.0-SNAPSHOT-all.jar ca.udes.smartagent.agent.AgentPiece salleA tcp://localhost:1883"
timeout /t 3 /nobreak >nul
start "Agent Salle B" /D "%~dp0agent-piece" cmd /k "java -cp target\agent-piece-1.0-SNAPSHOT-all.jar ca.udes.smartagent.agent.AgentPiece salleB tcp://localhost:1883"
timeout /t 3 /nobreak >nul
start "Agent Cuisine" /D "%~dp0agent-piece" cmd /k "java -cp target\agent-piece-1.0-SNAPSHOT-all.jar ca.udes.smartagent.agent.AgentPiece cuisine tcp://localhost:1883"
timeout /t 5 /nobreak >nul

echo [4/6] Coordinateur (openHAB REST)...
if not defined OPENHAB_URL set "OPENHAB_URL=http://localhost:8080"
start "Coordinateur" /D "%~dp0coordinateur" cmd /k "java -cp target\coordinateur-1.0-SNAPSHOT-all.jar ca.udes.smartagent.coordinateur.CoordinateurBatiment localhost 10"
timeout /t 3 /nobreak >nul

echo [5/6] Simulateur MQTT...
start "Simulateur MQTT" /D "%~dp0sensor-simulator" cmd /k "java -cp target\sensor-simulator-1.0-SNAPSHOT-all.jar ca.udes.smartagent.simulator.SensorSimulator"

echo [6/6] Ouverture du tableau de bord...
start "" "%OPENHAB_URL%/page/smartagent_iot"
echo.
echo Demarrage demande. Verifiez les 6 fenetres de logs.
echo Note : MODE_TEST_PANNE peut etre actif dans SensorSimulator.java.
pause
