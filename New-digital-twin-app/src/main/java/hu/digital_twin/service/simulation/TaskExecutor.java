package hu.digital_twin.service.simulation;

import hu.digital_twin.context.SimulationContext;
import hu.digital_twin.event.DataTransferEventHandler;
import hu.digital_twin.model.ProcessedPredictionData;
import hu.digital_twin.model.RequestData;
import hu.digital_twin.model.VmData;
import hu.mta.sztaki.lpds.cloud.simulator.iaas.VirtualMachine;
import hu.mta.sztaki.lpds.cloud.simulator.io.NetworkNode;
import hu.mta.sztaki.lpds.cloud.simulator.Timed;
import hu.mta.sztaki.lpds.cloud.simulator.iaas.resourcemodel.ResourceConsumption;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Feladatok végrehajtásáért felelős szolgáltatás
 *
 * Ez a szolgáltatás különböző típusú feladatok végrehajtását koordinálja
 * virtuális gépeken belül egy felhő szimulációs környezetben.
 */
@Service
public class TaskExecutor {

    /**
     * Nem skálázott feladatokat hajt végre egy adott VM-re
     *
     * Ez a metódus előre feldolgozott predikciós adatok alapján hajt végre
     * feladatokat anélkül, hogy automatikus skálázást alkalmazna.
     *
     * @param vm A virtuális gép, amelyen a feladatokat végre kell hajtani
     * @param predictionData Feldolgozott predikciós adatok, tartalmazzák a terheléseket és feladatokat
     * @param context Szimulációs kontextus, amely tartalmazza a globális állapotot
     * @throws NetworkNode.NetworkException Ha hálózati hiba történik a feladat végrehajtása során
     */
    public void executeNonScalingTasks(VirtualMachine vm, ProcessedPredictionData predictionData,
                                       SimulationContext context) throws NetworkNode.NetworkException {
        // VM egyedi azonosítójának lekérése
        String vmId = vm.getVa().id;

        // Átlagos terhelések és feladat utasítások lekérése az adott VM-hez
        List<Integer> tasks = predictionData.getTaskInstructionsPerMinute().get(vmId);

        // A feladatméret már tartalmazza a terhelésből számolt utasításszámot.
        if (tasks != null) {
            for (int task : tasks) {
                executeTask(vm, task, context, vmId);
            }
        }
    }

    /**
     * Baseline feladatok végrehajtása egy VM-en
     *
     * Ez a metódus alapvető terhelést szimulál egy VM-en, amely a legutóbbi
     * ismert használati adatok alapján számított.
     *
     * @param vm A virtuális gép, amelyen a baseline feladatokat végre kell hajtani
     * @param lastUpdateData Legutóbbi frissítési adatok, tartalmazzák a VM használati információkat
     * @param context Szimulációs kontextus
     * @param predictionLength A predikció hossza percekben
     * @throws NetworkNode.NetworkException Ha hálózati hiba történik
     */
    public void executeBaselineTasks(VirtualMachine vm, RequestData lastUpdateData,
                                     SimulationContext context, int predictionLength) throws NetworkNode.NetworkException {
        // VM adatok keresése a név alapján
        VmData vmData = findVmDataByName(vm.getVa().id, lastUpdateData);
        if (vmData == null) return; // Ha nem találjuk a VM adatokat, kilépünk

        // Végrehajtjuk a baseline feladatokat a predikció hosszának megfelelően
        for (int i = 0; i < predictionLength; i++) {
            // Baseline utasítások számának kiszámítása a VM aktuális használata alapján
            int instructions = calculateBaselineInstructions(vmData, context);
            executeTask(vm, instructions, context, vmData.getName());
        }
    }

    /**
     * Normál terhelésű VM-re egy feladat hozzárendelése
     *
     * Ez egy egyszerű wrapper metódus, amely egy feladatot hajt végre
     * egy VM-en normál körülmények között.
     *
     * @param vm A virtuális gép
     * @param vmId A VM azonosítója
     * @param task A feladat utasításainak száma
     * @param context Szimulációs kontextus
     * @throws NetworkNode.NetworkException Ha hálózati hiba történik
     */
    public void executeNormalTask(VirtualMachine vm, String vmId, int task,
                                  SimulationContext context) throws NetworkNode.NetworkException {
        executeTask(vm, task, context, vmId);
    }

    /**
     * Feladat elosztása egy VM és egy backup VM között
     *
     * Ez a metódus a feladat utasításait egyenlően osztja el a két VM között.
     *
     * @param originalVm Az eredeti virtuális gép
     * @param backupVm A backup virtuális gép
     * @param task A teljes feladat utasításainak száma
     * @param context Szimulációs kontextus
     * @param vmId A VM azonosítója
     * @throws NetworkNode.NetworkException Ha hálózati hiba történik
     */
    public void distributeTaskBetweenVms(VirtualMachine originalVm, VirtualMachine backupVm,
                                         int task, SimulationContext context,
                                         String vmId) throws NetworkNode.NetworkException {
        if (task < 0) {
            throw new IllegalArgumentException("Task instructions cannot be negative.");
        }
        long firstTask = Math.round(task * SimulationConstants.LOAD_SPLIT_RATIO);
        long secondTask = task - firstTask;

        // A VM kapacitása korlátozza az egy tick alatt feldolgozható mennyiséget.
        long startTime = Timed.getFireCount();
        if (firstTask > 0) {
            requireAcceptedTask(originalVm.newComputeTask(
                    firstTask,
                    ResourceConsumption.unlimitedProcessing,
                    createDataTransferHandler(context, originalVm, vmId,
                            () -> context.getMetrics().recordTaskCompletion(
                                    Timed.getFireCount() - startTime))
            ), vmId);
        }

        // Feladat végrehajtása a backup VM-en
        if (secondTask > 0) {
            long backupStartTime = Timed.getFireCount();
            requireAcceptedTask(backupVm.newComputeTask(
                    secondTask,
                    ResourceConsumption.unlimitedProcessing,
                    createDataTransferHandler(context, backupVm, vmId,
                            () -> context.getMetrics().recordTaskCompletion(
                                    Timed.getFireCount() - backupStartTime))
            ), backupVm.getVa().id);
        }

        // Metrikák frissítése a teljes feladat mennyiségével
        context.getMetrics().addTasks(task);
    }

    /**
     * Privát metódus egy feladat végrehajtásához egy VM-en
     *
     * Ez a központi metódus, amely ténylegesen végrehajtja a feladatokat.
     * Létrehozza a szükséges event handlereket.
     *
     * @param vm A virtuális gép
     * @param task A feladat utasításainak száma
     * @param context Szimulációs kontextus
     * @param vmId A VM azonosítója
     * @throws NetworkNode.NetworkException Ha hálózati hiba történik
     */
    private void executeTask(VirtualMachine vm, int task, SimulationContext context, String vmId)
            throws NetworkNode.NetworkException {
        if (task < 0) {
            throw new IllegalArgumentException("Task instructions cannot be negative.");
        }
        if (task == 0) {
            return;
        }

        // Új számítási feladat indítása a VM-en
        long startTime = Timed.getFireCount();
        requireAcceptedTask(vm.newComputeTask(
                task,
                ResourceConsumption.unlimitedProcessing,
                createDataTransferHandler(context, vm, vmId,
                        () -> context.getMetrics().recordTaskCompletion(
                                Timed.getFireCount() - startTime))
        ), vmId);

        // Metrikák frissítése a végrehajtott feladatok számával
        context.getMetrics().addTasks(task);
    }

    private void requireAcceptedTask(ResourceConsumption consumption, String vmId) {
        if (consumption == null) {
            throw new IllegalStateException("VM could not accept compute task: " + vmId);
        }
    }

    /**
     * VM adatok keresése név alapján
     *
     * @param vmName A keresett VM neve
     * @param requestData A kérés adatok, amelyek tartalmazzák a VM listát
     * @return A talált VmData objektum vagy null, ha nem található
     */
    private VmData findVmDataByName(String vmName, RequestData requestData) {
        return requestData.getVmData().stream()
                .filter(vd -> vd.getName().equals(vmName))
                .findFirst()
                .orElse(null);
    }

    /**
     * Baseline utasítások számának kiszámítása
     *
     * A számítás a VM aktuális használati százaléka és a maximális
     * utasítás/másodperc érték alapján történik.
     *
     * @param vmData A VM adatok
     * @param context Szimulációs kontextus
     * @return A kiszámított utasítások száma
     */
    private int calculateBaselineInstructions(VmData vmData, SimulationContext context) {
        return (int) Math.round(SimulationConstants.SECONDS_PER_MINUTE *
                (vmData.getUsage() / 100.0) * context.getMaxInstrPerSecond().get(vmData.getName()));
    }

    /**
     * Adatátviteli event handler létrehozása
     * Ez a metódus létrehoz egy event handlert, amely az adatátviteli műveleteket
     * kezeli a feladat végrehajtása során.
     *
     * @param context Szimulációs kontextus
     * @param vm A virtuális gép
     * @param vmId A VM azonosítója
     * @return Új DataTransferEventHandler példány
     */
    private DataTransferEventHandler createDataTransferHandler(SimulationContext context, VirtualMachine vm, String vmId) {
        return createDataTransferHandler(context, vm, vmId, () -> {});
    }

    private DataTransferEventHandler createDataTransferHandler(
            SimulationContext context,
            VirtualMachine vm,
            String vmId,
            Runnable completionMetric
    ) {
        return new DataTransferEventHandler(
                context.getIaasContext(),           // IaaS kontextus
                vm,                                 // Virtuális gép
                context.getFileSizes().get(vmId),   // Fájl méretek a VM-hez
                // Lambda kifejezés, amely frissíti a metrikákat amikor adatátvitel történik
                () -> {
                    context.getMetrics().addMovedData(context.getFileSizes().get(vmId));
                    completionMetric.run();
                }
        );
    }
}