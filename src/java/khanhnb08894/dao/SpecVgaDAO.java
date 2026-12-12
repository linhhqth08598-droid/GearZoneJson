package khanhnb08894.dao;

import fourSome.model.SpecVga;
import fourSome.util.JsonTableAccess;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class SpecVgaDAO {
    public List<SpecVga> getAll(){try{return JsonTableAccess.list("spec_vga",SpecVga.class);}catch(Exception ex){System.err.println("[SpecVgaDAO.getAll] "+ex.getMessage());return new ArrayList<>();}}
    public boolean insert(int partId,String gpuChipset,int vramCapacityGb,int recommendedPsuWatts){return insertFull(partId,gpuChipset,vramCapacityGb,"GDDR6",recommendedPsuWatts,Math.max(75,recommendedPsuWatts/2),"8-pin",280,"PCIe 4.0 x16",1,3);}
    public boolean update(int partId,String gpuChipset,int vramCapacityGb,int recommendedPsuWatts){return updateFull(partId,gpuChipset,vramCapacityGb,"GDDR6",recommendedPsuWatts,Math.max(75,recommendedPsuWatts/2),"8-pin",280,"PCIe 4.0 x16",1,3);}
    public boolean insertFull(int partId,String gpuChipset,int vramCapacityGb,String vramType,int recommendedPsuWatts,int tgpWatts,String powerConnectors,int lengthMm,String pcieInterface,int hdmiPorts,int displayportPorts){
        return insertFull(partId,gpuChipset,vramCapacityGb,vramType,recommendedPsuWatts,tgpWatts,powerConnectors,lengthMm,pcieInterface,hdmiPorts,displayportPorts,"2.1","1.4");
    }
    public boolean insertFull(int partId,String gpuChipset,int vramCapacityGb,String vramType,int recommendedPsuWatts,int tgpWatts,String powerConnectors,int lengthMm,String pcieInterface,int hdmiPorts,int displayportPorts,String hdmiVersion,String displayportVersion){
        try{JsonObject r=new JsonObject();r.addProperty("part_id",partId);r.addProperty("gpu_chipset",gpuChipset);r.addProperty("vram_capacity_gb",vramCapacityGb);
            r.addProperty("vram_type",clean(vramType,"GDDR6"));r.addProperty("recommended_psu_watts",recommendedPsuWatts);r.addProperty("tgp_watts",tgpWatts>0?tgpWatts:Math.max(75,recommendedPsuWatts/2));
            r.addProperty("power_connectors",clean(powerConnectors,"8-pin"));r.addProperty("length_mm",lengthMm>0?lengthMm:280);r.addProperty("pcie_interface",clean(pcieInterface,"PCIe 4.0 x16"));
            r.addProperty("hdmi_ports",Math.max(0,hdmiPorts));r.addProperty("displayport_ports",Math.max(0,displayportPorts));r.addProperty("hdmi_version",clean(hdmiVersion,"2.1"));r.addProperty("displayport_version",clean(displayportVersion,"1.4"));r.addProperty("status","ACTIVE");
            return JsonTableAccess.insert("spec_vga","part_id",r,"Add VGA specification");
        }catch(Exception e){e.printStackTrace();return false;}
    }
    public boolean updateFull(int partId,String gpuChipset,int vramCapacityGb,String vramType,int recommendedPsuWatts,int tgpWatts,String powerConnectors,int lengthMm,String pcieInterface,int hdmiPorts,int displayportPorts){
        return updateFull(partId,gpuChipset,vramCapacityGb,vramType,recommendedPsuWatts,tgpWatts,powerConnectors,lengthMm,pcieInterface,hdmiPorts,displayportPorts,"2.1","1.4");
    }
    public boolean updateFull(int partId,String gpuChipset,int vramCapacityGb,String vramType,int recommendedPsuWatts,int tgpWatts,String powerConnectors,int lengthMm,String pcieInterface,int hdmiPorts,int displayportPorts,String hdmiVersion,String displayportVersion){
        try{return JsonTableAccess.set("spec_vga","part_id",partId,Map.ofEntries(Map.entry("gpu_chipset",gpuChipset==null?"":gpuChipset),Map.entry("vram_capacity_gb",vramCapacityGb),
            Map.entry("vram_type",clean(vramType,"GDDR6")),Map.entry("recommended_psu_watts",recommendedPsuWatts),Map.entry("tgp_watts",tgpWatts>0?tgpWatts:Math.max(75,recommendedPsuWatts/2)),
            Map.entry("power_connectors",clean(powerConnectors,"8-pin")),Map.entry("length_mm",lengthMm>0?lengthMm:280),Map.entry("pcie_interface",clean(pcieInterface,"PCIe 4.0 x16")),
            Map.entry("hdmi_ports",Math.max(0,hdmiPorts)),Map.entry("displayport_ports",Math.max(0,displayportPorts)),Map.entry("hdmi_version",clean(hdmiVersion,"2.1")),Map.entry("displayport_version",clean(displayportVersion,"1.4"))),"Update VGA specification");
        }catch(Exception e){e.printStackTrace();return false;}
    }
    private static String clean(String s,String d){return s==null||s.trim().isEmpty()?d:s.trim();}
}