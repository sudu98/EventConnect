package com.project.eventconnect.shared.service;

import org.springframework.web.multipart.MultipartFile;


public interface FileStoragePort {


    String uploadFile(String objectName, MultipartFile file);

}
