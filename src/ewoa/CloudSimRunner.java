package ewoa;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;

import org.cloudbus.cloudsim.Cloudlet;
import org.cloudbus.cloudsim.CloudletSchedulerSpaceShared;
import org.cloudbus.cloudsim.Datacenter;
import org.cloudbus.cloudsim.DatacenterBroker;
import org.cloudbus.cloudsim.DatacenterCharacteristics;
import org.cloudbus.cloudsim.Host;
import org.cloudbus.cloudsim.Log;
import org.cloudbus.cloudsim.Pe;
import org.cloudbus.cloudsim.UtilizationModel;
import org.cloudbus.cloudsim.UtilizationModelFull;
import org.cloudbus.cloudsim.Vm;
import org.cloudbus.cloudsim.VmAllocationPolicySimple;
import org.cloudbus.cloudsim.VmSchedulerTimeShared;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

public class CloudSimRunner {

    // Replays the optimized assignment inside CloudSim 3.0.3 simulation engine
    public static double replay(Model model, int[] assign) throws Exception {
        int n = assign.length;
        int m = model.vmMips.length;

        // Disable verbose CloudSim logging
        Log.disable();

        // 1. Initialize CloudSim library
        CloudSim.init(1, Calendar.getInstance(), false);

        // 2. Create Datacenter Hosts
        List<Host> hostList = new ArrayList<>();
        int numHosts = 2; // Scale hosts to accommodate large VM counts (40-120)

        for (int h = 0; h < numHosts; h++) {
            List<Pe> peList = new ArrayList<>();
            // Each host has 128 PEs, each with max 3000 MIPS capacity
            for (int p = 0; p < 256; p++) {
                peList.add(new Pe(p, new PeProvisionerSimple(3000)));
            }

            hostList.add(new Host(
                    h,
                    new RamProvisionerSimple(1048576), // 1TB RAM
                    new BwProvisionerSimple(10000000000L),
                    1000000L,
                    peList,
                    new VmSchedulerTimeShared(peList)
            ));
        }

        // 3. Create Datacenter Characteristics
        DatacenterCharacteristics chara = new DatacenterCharacteristics(
                "x86", "Linux", "Xen", hostList, 10.0, 3.0, 0.05, 0.001, 0.0
        );

        Datacenter dc = new Datacenter("DC1", chara,
                new VmAllocationPolicySimple(hostList), new ArrayList<>(), 0);

        // 4. Create Broker
        DatacenterBroker broker = new DatacenterBroker("Broker");
        int uid = broker.getId();

        // 5. Create Virtual Machines
        List<Vm> vmList = new ArrayList<>();
        for (int j = 0; j < m; j++) {
            vmList.add(new Vm(
            		j, uid, model.vmMips[j], model.vmCores[j], 8192, 500000, 16384,
                    "Xen", new CloudletSchedulerSpaceShared()
            ));
        }

        // 6. Create Cloudlets (Tasks)
        UtilizationModel full = new UtilizationModelFull();
        List<Cloudlet> cloudletList = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Cloudlet c = new Cloudlet(
                    i, (long) model.taskLength[i], 1, 300, 300,
                    full, full, full
            );
            c.setUserId(uid);
            cloudletList.add(c);
        }

        // Submit VMs and Cloudlets to Broker
        broker.submitVmList(vmList);
        broker.submitCloudletList(cloudletList);

        // Replay algorithm's task-to-VM assignment mapping
        for (int i = 0; i < n; i++) {
            broker.bindCloudletToVm(cloudletList.get(i).getCloudletId(), vmList.get(assign[i]).getId());
        }

        // 7. Start Simulation Engine
        CloudSim.startSimulation();

        List<Cloudlet> done = broker.getCloudletReceivedList();
        CloudSim.stopSimulation();

        // 8. Compute Makespan (Schedule Length) from CloudSim finish times
        double makespan = 0;
        HashSet<Integer> usedVms = new HashSet<>();
        boolean allOk = true;

        for (Cloudlet c : done) {
            makespan = Math.max(makespan, c.getFinishTime());
            usedVms.add(c.getVmId());
            if (c.getCloudletStatus() != Cloudlet.SUCCESS) {
                allOk = false;
            }
        }

        System.out.println("  [CloudSim Verification] Distinct VMs used: " + usedVms.size() + "/" + m
                + " | Cloudlets finished: " + done.size() + "/" + n
                + " | All Success: " + allOk);

        return makespan;
    }

    public static void main(String[] args) throws Exception {
        Model model = new Model(500, 40, 1L);

        System.out.println("Validating Mathematical Model against CloudSim Engine (500 Tasks, 40 VMs)...");

        // 1. WOA Validation
        WOA woa = new WOA(model);
        int[] assignWOA = woa.run(30, 100, 42L);
        double mathMakespanWOA = model.evaluate(assignWOA)[0];
        double cloudSimMakespanWOA = replay(model, assignWOA);

        System.out.printf("%-10s -> Analytical Formula: %8.2fs | CloudSim Engine: %8.2fs\n",
                "WOA", mathMakespanWOA, cloudSimMakespanWOA);

        // 2. EWOA Validation
        EWOA ewoa = new EWOA(model);
        int[] assignEWOA = ewoa.run(30, 100, 42L);
        double mathMakespanEWOA = model.evaluate(assignEWOA)[0];
        double cloudSimMakespanEWOA = replay(model, assignEWOA);

        System.out.printf("%-10s -> Analytical Formula: %8.2fs | CloudSim Engine: %8.2fs\n",
                "EWOA", mathMakespanEWOA, cloudSimMakespanEWOA);
    }
}