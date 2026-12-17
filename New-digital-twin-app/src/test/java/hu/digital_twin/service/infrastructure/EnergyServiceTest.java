package hu.digital_twin.service.infrastructure;

import hu.digital_twin.context.IaaSContext;
import hu.mta.sztaki.lpds.cloud.simulator.Timed;
import hu.u_szeged.inf.fog.simulator.util.EnergyDataCollector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnergyServiceTest {

    @AfterEach
    void cleanUp() {
        EnergyDataCollector.energyCollectors.clear();
        EnergyDataCollector.readings.clear();
        Timed.resetTimed();
    }

    @Test
    void includesTheLastUnfinishedMeteringPeriod() throws Exception {
        Timed.resetTimed();
        // 60 mp-es mérési ciklus: 60 és 90 mp után is arányos fogyasztást várunk
        double oneMinute = measureIdleEnergy(60);
        double oneAndHalfMinutes = measureIdleEnergy(90);

        // Üresjárat: 200 W gép + a lemez/hálózat alapfogyasztása
        assertEquals(true, oneMinute >= 200.0 / 1000 / 60);
        assertEquals(1.5, oneAndHalfMinutes / oneMinute, 0.01);
    }

    private double measureIdleEnergy(int seconds) throws Exception {
        PowerStateService power = new PowerStateService();
        RepositoryService repositories = new RepositoryService(power);
        IaaSContext context = new IaaSManagerService(repositories,
                new PhysicalMachineService(repositories, new NetworkConfigurationService()),
                power).initializeIaaS(1);
        Timed.simulateUntilLastEvent();

        EnergyService energyService = new EnergyService();
        energyService.setupEDC(context);
        Timed.simulateUntil(Timed.getFireCount() + seconds * 1000L);
        double energy = energyService.stopEDC();
        Timed.resetTimed();
        return energy;
    }
}
