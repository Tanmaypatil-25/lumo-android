import java.io.*;
import java.util.*;

public class CheckProperties {
    public static void main(String[] args) throws Exception {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("keystore.properties")) {
            p.load(in);
        }

        String[] keys = {
            "LUMO_UPLOAD_STORE_FILE",
            "LUMO_UPLOAD_STORE_PASSWORD",
            "LUMO_UPLOAD_KEY_ALIAS",
            "LUMO_UPLOAD_KEY_PASSWORD"
        };

        for (String key : keys) {
            System.out.println(key + " present: " +
                (p.getProperty(key) != null && !p.getProperty(key).isBlank()));
        }

        System.out.println("Store path: [" +
            p.getProperty("LUMO_UPLOAD_STORE_FILE") + "]");
    }
}
