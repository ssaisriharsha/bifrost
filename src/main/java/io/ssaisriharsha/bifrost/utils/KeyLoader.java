package io.ssaisriharsha.bifrost.utils;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class KeyLoader {
    public static String loadPublicKey(String keyPath) throws IOException {
        Path path = Path.of(keyPath);
        if(Files.notExists(path)) throw new FileNotFoundException();
        List<String> publicKey = Files.readAllLines(path);
        StringBuilder keyContent = new StringBuilder();
        for(int i=1; i< publicKey.size()-1; i++) {
            keyContent.append(publicKey.get(i));
        }
        return keyContent.toString();
    }
}
