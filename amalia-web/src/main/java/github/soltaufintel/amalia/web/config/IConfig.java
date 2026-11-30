package github.soltaufintel.amalia.web.config;

public interface IConfig {

    /**
     * @param key -
     * @return null if property does not exist
     */
    default String get(String key) {
        return get(key, null);
    }

    /**
     * If property value starts with "!!" the following value is used as environment variable and its value is returned.
     * 
     * @param key -
     * @param defaultValue -
     * @return defaultValue if property does not exist.
     */
    String get(String key, String defaultValue);
    
    default int getInt(String key, int defaultValue) {
        String a = get(key, null);
        return a == null ? defaultValue : Integer.parseInt(a);
    }
}
