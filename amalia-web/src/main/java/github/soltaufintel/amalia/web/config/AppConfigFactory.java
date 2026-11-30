package github.soltaufintel.amalia.web.config;

public class AppConfigFactory {
    public static AppConfigFactory factory = new AppConfigFactory();

    public IAppConfig create() {
        return new AppConfig();
    }
}
