package github.soltaufintel.amalia.web.config;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Gives access to the application configuration
 * 
 * <p>
 * Takes config filename from CONFIG env var. If it's not set
 * "AppConfig.properties" is used. If "AppConfig.properties" does not exist
 * "/AppConfig.properties" will be used.
 * </p>
 */
public class AppConfig implements IAppConfig {
    private final Properties properties;
    private final String configFile;

    public AppConfig() {
        String dn = System.getenv("CONFIG");
        if (dn == null || dn.isBlank()) {
            dn = "AppConfig.properties";
            if (!new File(dn).isFile()) {
                dn = "/AppConfig.properties";
            }
        } else if (!new File(dn).isFile() && !dn.startsWith("/")) {
            dn = "/" + dn;
        }
        properties = new Properties();
        configFile = load(dn);
    }
    
    /** for test */
    public AppConfig(Properties properties, String configFile) {
        this.properties = properties;
        this.configFile = configFile;
    }
    
    /**
     * @param dn name of config file
     * @return name of used config file
     */
    protected String load(String dn) {
        try {
            properties.load(new FileReader(dn));
        } catch (IOException e) {
            throw new RuntimeException("Error reading file " + new File(dn).getAbsolutePath() + ": " + e.getMessage(), e);
        }
        return dn;
    }

    @Override
    public String get(String key, String pDefault) {
        String ret = properties.getProperty(key);
        if (ret != null && ret.startsWith("!!")) {
            ret = System.getenv(ret.substring("!!".length()));
        }
        return ret == null ? pDefault : ret;
    }
    
    /**
     * separator is ","
     * @param key -
     * @return separated trimmed values, no empty values, null if key does not exist, empty list if value is empty
     */
    @Override
    public List<String> getList(String key) {
        var r = get(key, null);
        if (r == null) {
            return null;
        }
        List<String> ret = new ArrayList<>();
        for (String i : r.split(",")) {
            if (!i.isBlank()) {
                ret.add(i.trim());
            }
        }
        return ret;
    }

    @Override
    public String getFilename() {
        return configFile;
    }

    /**
     * @return port number from configuration file
     * (or if not set default from env var 'PORT'
     *  or if not set built-in value 8080)
     */
    @Override
    public int getPort() {
        int de = 8080;
        String p = System.getenv("PORT");
        if (p != null && !p.isBlank()) {
            de = Integer.parseInt(p);
        }
        return getInt("port", de);
    }

    @Override
    public List<Integer> getPorts() {
    	List<Integer> ports = splitPorts(System.getenv("PORTS"));
    	if (ports == null) {
    		ports = splitPorts(get("PORTS"));
    	}
    	return ports;
    }
    
    private List<Integer> splitPorts(String ports) {
        if (ports != null && !ports.isBlank()) {
        	List<Integer> ret = new ArrayList<>();
        	for (String i : ports.split(",")) {
        		ret.add(Integer.parseInt(i.trim()));
        	}
        	return ret;
        }
        return null;
    	
    }
}
