package github.soltaufintel.amalia.web.builder;

import github.soltaufintel.amalia.web.config.IConfig;

/**
 * Initialize anything during web app boot phase
 */
public interface Initializer {

    void init(IConfig config);
}
