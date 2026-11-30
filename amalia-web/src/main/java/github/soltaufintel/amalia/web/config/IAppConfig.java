package github.soltaufintel.amalia.web.config;

import java.util.List;

public interface IAppConfig extends IConfig {
    
    List<String> getList(String key);

    String getFilename();

    default boolean isDevelopment() {
        return "true".equals(get("development"));
    }

    /**
     * @param key
     * @return true if the key exists and has got a non-empty value
     */
    default boolean hasFilledKey(String key) {
        String value = get(key);
        return value != null && !value.isBlank();
    }

    int getPort();

    List<Integer> getPorts();
}
