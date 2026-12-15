package hu.digital_twin.monitor;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Component;

import java.io.IOException;

import java.lang.management.ManagementFactory;

import java.lang.management.OperatingSystemMXBean;

import java.lang.management.MemoryMXBean;

import java.nio.file.*;

import java.time.LocalDateTime;

import java.time.format.DateTimeFormatter;



@Component

public class ResourceMonitor {



    private final OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();

    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

    private final String LOG_FILE = "system_resources.csv";



    // 1 másodpercenként mér (1000 ms)

    @Scheduled(fixedRate = 1000)

    public void logResources() {

        // --- CPU MÉRÉS ---

        // A rendszer átlagos terhelése (System Load Average)

        double systemLoad = osBean.getSystemLoadAverage();



        // Ha részletesebb CPU kell (pl. Process CPU Load), ahhoz castolni kell:

        double processCpuLoad = 0.0;

        if (osBean instanceof com.sun.management.OperatingSystemMXBean) {

            processCpuLoad = ((com.sun.management.OperatingSystemMXBean) osBean).getProcessCpuLoad() * 100;

        }



        // --- RAM MÉRÉS ---

        // Heap memória (amit a Java objektumok használnak)

        long heapUsed = memoryBean.getHeapMemoryUsage().getUsed() / (1024 * 1024); // MB-ban

        long heapMax = memoryBean.getHeapMemoryUsage().getMax() / (1024 * 1024);   // MB-ban



        // Időbélyeg

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME);



        // Kiírás CSV-be

        String csvLine = String.format("%s;%.2f;%d;%d%n",

                timestamp, processCpuLoad, heapUsed, heapMax);



        writeToCsv(csvLine);

    }



    private void writeToCsv(String line) {

        try {

            Path path = Paths.get(LOG_FILE);

            if (!Files.exists(path)) {

                Files.writeString(path, "Time;CPU_Load_Percent;Heap_Used_MB;Heap_Max_MB\n", StandardOpenOption.CREATE);

            }

            Files.writeString(path, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

        } catch (IOException e) {

            System.err.println("Nem sikerült a rendszeradatokat menteni: " + e.getMessage());

        }

    }

}
