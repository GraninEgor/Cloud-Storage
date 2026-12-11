package org.example.cloudstorage.core.util;

import lombok.RequiredArgsConstructor;
import org.example.cloudstorage.core.security.CurrentUserProvider;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StoragePathResolver {

    private final CurrentUserProvider currentUserProvider;

    public String buildAbsolutePath(String path){
        if (path.equals("/")){
            return currentUserProvider.getUserPrefix() + path;
        }
        else{
            return currentUserProvider.getUserPrefix() + "/" + path;
        }
    }

    public String buildAbsolutePath(String path, String fileName){
        if (path.equals("/")){
            return currentUserProvider.getUserPrefix() + path + fileName;
        }
        else{
            return currentUserProvider.getUserPrefix() + "/" + path + fileName;
        }
    }
}
