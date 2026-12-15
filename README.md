# Digital Twin – IoT/Fog/Cloud szimuláció

Ez a repository egy digitális iker alapú szimulációs rendszert tartalmaz. A Java Spring Boot szolgáltatások virtuális gépek és IoT/Fog/Cloud környezetek adatait fogadják, tárolják és dolgozzák fel; szimulációkat, előrejelzéseket és skálázási javaslatokat készítenek. A React-alapú webes felület ezeket az adatokat és eredményeket jeleníti meg.

## Mappák

- **`digital-twin-frontend/`** – React, TypeScript és Vite alapú webes kezelőfelület.
- **`New-digital-twin-app/`** – a digitális iker aktuális Java/Spring Boot alkalmazása; adatkezelés, szimulációk és előrejelzések.
- **`Old-digital-twin-app/digital-twin-app/`** – a Java alkalmazás korábbi változata, összehasonlításhoz és referencia céljára.
- **`dummy-app/`** – teszt- és szimulációs adatokat előállító Java alkalmazás, amely API-n keresztül adatokat küld a digitális ikernek; a kapott fájlokat és grafikonokat is tartalmazza.

A Java alkalmazások Maven-projektek. A frontend külön Node.js/npm projektként, a `digital-twin-frontend/` mappából építhető és indítható.