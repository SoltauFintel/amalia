package github.soltaufintel.amalia.web.templating;

import org.pmw.tinylog.Logger;

import com.github.template72.compiler.CompiledTemplates;
import com.github.template72.compiler.TemplateCompiler;
import com.github.template72.compiler.TemplateCompilerBuilder;
import com.github.template72.loader.TemplateFileCache;

import github.soltaufintel.amalia.web.action.Page;
import github.soltaufintel.amalia.web.builder.Initializer;
import github.soltaufintel.amalia.web.config.IAppConfig;
import github.soltaufintel.amalia.web.config.IConfig;

public class TemplatesInitializer implements Initializer {
    private final String[] pages;
    
    /**
     * @param pages short file names of all directly used templates,
     *              but without templates which use the formula generator
     */
    public TemplatesInitializer(String ...pages) {
        this.pages = pages;
    }
    
    @Override
    public void init(IConfig config) {
        _init(config, pages);
    }
    
    public static void _init(IConfig config, String[] pages) {
        for (String template : pages) {
            Logger.debug("template: " + template);
        }
        TemplateCompiler compiler = new TemplateCompilerBuilder().withUTF8Loader().build();
        boolean development = false;
        if (config instanceof IAppConfig c) {
            development = c.isDevelopment();
        }
        Page.templates = new CompiledTemplates(compiler, new TemplateFileCache(), development, pages);
    }
}
