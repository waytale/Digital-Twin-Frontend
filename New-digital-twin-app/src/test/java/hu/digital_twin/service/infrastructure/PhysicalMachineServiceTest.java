package hu.digital_twin.service.infrastructure;

import hu.digital_twin.builder.VmBuilder;
import hu.digital_twin.context.IaaSContext;
import hu.digital_twin.context.SimulationContext;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.model.VmData;
import hu.digital_twin.service.simulation.SimulationLifecycleManager;
import hu.digital_twin.service.simulation.TaskExecutor;
import hu.mta.sztaki.lpds.cloud.simulator.Timed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhysicalMachineServiceTest {

    @Test
    void hostCanAllocateVmAtDefaultComputeCapacity() throws Exception {
        Timed.resetTimed();
        try {
            PowerStateService powerStateService = new PowerStateService();
            RepositoryService repositoryService = new RepositoryService(powerStateService);
            PhysicalMachineService physicalMachineService = new PhysicalMachineService(
                    repositoryService,
                    new NetworkConfigurationService()
            );
            IaaSManagerService iaasManagerService = new IaaSManagerService(
                    repositoryService,
                    physicalMachineService,
                    powerStateService
            );

            IaaSContext iaasContext = iaasManagerService.initializeIaaS(1);
            SimulationContext context = new SimulationContext(iaasContext);
            new VmBuilder()
                    .withName("Virtual Machine 1")
                    .withStartupProcess(0)
                    .withNetworkTraffic(0)
                    .withDisk(0)
                    .withResources(4, 1_000, 8_192)
                    .build(context);

            Timed.simulateUntilLastEvent();

            var deployedVms = iaasContext.iaas.machines.get(0).listVMs();
            assertEquals(1, deployedVms.size());

            context.getMaxInstrPerSecond().put("Virtual Machine 1", 4_000_000L);
            context.getFileSizes().put("Virtual Machine 1", 0);
            VmData vmData = new VmData();
            vmData.setName("Virtual Machine 1");
            vmData.setUsage(50);
            RequestData lastUpdateData = new RequestData();
            lastUpdateData.setVmData(List.of(vmData));
            new TaskExecutor().executeBaselineTasks(
                    deployedVms.iterator().next(), lastUpdateData, context, 1);

            assertTrue(context.getMetrics().getTotalTasks() > 0);
        } finally {
            Timed.resetTimed();
        }
    }

    @Test
    void splitsMaximumPredictedLoadWithoutNegativeConsumption() throws Exception {
        Timed.resetTimed();
        try {
            PowerStateService powerStateService = new PowerStateService();
            RepositoryService repositoryService = new RepositoryService(powerStateService);
            PhysicalMachineService physicalMachineService = new PhysicalMachineService(
                    repositoryService,
                    new NetworkConfigurationService()
            );
            IaaSManagerService iaasManagerService = new IaaSManagerService(
                    repositoryService,
                    physicalMachineService,
                    powerStateService
            );
            SimulationContext context = new SimulationContext(
                    iaasManagerService.initializeIaaS(2));
            var originalVm = new VmBuilder()
                    .withName("Original VM")
                    .withStartupProcess(0)
                    .withNetworkTraffic(0)
                    .withDisk(0)
                    .withResources(4, 1_000, 8_192)
                    .build(context);
            var backupVm = new VmBuilder()
                    .withName("Backup VM")
                    .withStartupProcess(0)
                    .withNetworkTraffic(0)
                    .withDisk(0)
                    .withResources(4, 1_000, 8_192)
                    .build(context);

            Timed.simulateUntilLastEvent();
            context.getFileSizes().put("Original VM", 0);

            new TaskExecutor().distributeTaskBetweenVms(
                    originalVm,
                    backupVm,
                    101,
                    context,
                    "Original VM"
            );

            assertEquals(101, context.getMetrics().getTotalTasks());
            Timed.simulateUntilLastEvent();
            assertEquals(2, context.getMetrics().getTaskCompletionTimeDistribution()
                    .values().stream().mapToInt(Integer::intValue).sum());
        } finally {
            Timed.resetTimed();
        }
    }

    @Test
    void simulationFailsClearlyWhenNoVmCanBeDeployed() throws Exception {
        Timed.resetTimed();
        try {
            PowerStateService powerStateService = new PowerStateService();
            RepositoryService repositoryService = new RepositoryService(powerStateService);
            PhysicalMachineService physicalMachineService = new PhysicalMachineService(
                    repositoryService,
                    new NetworkConfigurationService()
            );
            IaaSManagerService iaasManagerService = new IaaSManagerService(
                    repositoryService,
                    physicalMachineService,
                    powerStateService
            );
            SimulationContext context = new SimulationContext(
                    iaasManagerService.initializeIaaS(1));
            SimulationLifecycleManager lifecycleManager = new SimulationLifecycleManager(
                    null, null, null, null, null);

            IllegalStateException exception = assertThrows(
                    IllegalStateException.class,
                    () -> lifecycleManager.startSimulation(context)
            );

            assertTrue(exception.getMessage().contains("No virtual machines were deployed"));

            // Kért, de el nem helyezett VM esetén a hiba megnevezi a VM-et
            context.getMaxInstrPerSecond().put("vm-missing", 1L);
            IllegalStateException missingVm = assertThrows(
                    IllegalStateException.class,
                    () -> lifecycleManager.startSimulation(context)
            );
            assertTrue(missingVm.getMessage().contains("vm-missing"));
        } finally {
            Timed.resetTimed();
        }
    }
}
