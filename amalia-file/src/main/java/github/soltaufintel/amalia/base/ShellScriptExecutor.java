package github.soltaufintel.amalia.base;

import java.io.File;
import java.io.FileWriter;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

import org.apache.commons.io.FileUtils;
import org.pmw.tinylog.Logger;

/**
* Execute Linux shell script or Windows batch file
*/
public class ShellScriptExecutor {
   private String prefix = "ShellScriptExecutor";
   /** in minutes */
   private int timeout = 60;
   private File log;
   private int exitValue;
   private boolean wait = true;
   protected Process process;
   
   /**
    * @param cmd shell script multi-line content
    * @param workDir working directory
    */
   public void execute(String cmd, File workDir) {
       try {
           File batch = File.createTempFile(prefix, FileService.isWindows() ? ".bat" : ".sh");
           try (FileWriter w = new FileWriter(batch)) {
               w.write(cmd);
           }
           execute(getProcessBuilder(batch.getAbsolutePath()), workDir);
           if (wait) {
               batch.delete();
           }
       } catch (Exception e) {
           throw new RuntimeException(e);
       }
   }
   
   public String executeAndGetLog(String cmd, File workDir) {
       execute(cmd, workDir);
       return getLogText();
   }

   protected ProcessBuilder getProcessBuilder(String batch) {
       if (FileService.isWindows()) {
           return new ProcessBuilder("cmd", "/c", batch);
       } else {
           return new ProcessBuilder("sh", batch);
       }
   }

   protected final void execute(ProcessBuilder pb, File workDir) {
       try {
           log = File.createTempFile(prefix + "-" + TempDirService.timestamp(), ".log");
           deleteOldFiles(log.getParentFile());
           pb.directory(workDir);
           pb.redirectErrorStream(true);
           pb.redirectOutput(log);
           if (!wait) {
               pb.inheritIO();
           }
           
           process = pb.start();
           
           if (wait) {
               boolean exit = process.waitFor(timeout, TimeUnit.MINUTES);
               if (!exit) {
                   throw new RuntimeException("Batch execution lasts too long! Timeout: " + timeout + "'");
               }
               exitValue = process.exitValue();
           } else {
               info("pid " + process.pid());
               process.onExit().whenComplete((process, a) -> {
                   info("onExit -> whenComplete");
               });
           }
       } catch (Throwable e) {
           throw new RuntimeException(e);
       }
   }

   protected void deleteOldFiles(File parent) {
       File[] files = parent.listFiles();
       if (files != null) {
           final long nowMinus2d = Instant.now().minus(2, ChronoUnit.DAYS).toEpochMilli();
           
           for (File file : files) {
               if (file.exists() && file.isFile() && file.getName().startsWith(prefix) && file.lastModified() < nowMinus2d) {
                   try {
                       FileUtils.delete(file);
                   } catch (Exception e) {
                   }
               }
           }
       }
   }

   public String getPrefix() {
       return prefix;
   }

   public void setPrefix(String prefix) {
       this.prefix = prefix;
   }

   public int getTimeout() {
       return timeout;
   }

   public void setTimeout(int timeout) {
       this.timeout = timeout;
   }

   public File getLog() {
       return log;
   }
   
   public String getLogText() {
       return FileService.loadPlainTextFile(log);
   }
   
   public void cleanup() {
       if (log != null) {
           log.delete();
           log = null;
       }
   }

   public int getExitValue() {
       return exitValue;
   }
   
   protected void info(String msg) {
       Logger.info(msg);
   }

   public boolean isWait() {
       return wait;
   }

   public void setWait(boolean wait) {
       this.wait = wait;
   }
}
