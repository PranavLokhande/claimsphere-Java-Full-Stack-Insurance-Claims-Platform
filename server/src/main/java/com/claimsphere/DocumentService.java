package com.claimsphere;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.core.io.*;
import java.io.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
@Service
class DocumentService {
    private final ClaimService service;private final Path root;
    DocumentService(ClaimService service,@Value("${app.upload-directory}") String root){this.service=service;this.root=Path.of(root).toAbsolutePath().normalize();}
    @Transactional DocumentView upload(Jwt jwt,Long id,MultipartFile file) throws IOException {
        var actor=service.actor(jwt);service.accessible(id,actor);
        var c=service.claims.lockById(id).orElseThrow();
        if(actor.role!=Role.CUSTOMER||!(c.status==ClaimStatus.SUBMITTED||c.status==ClaimStatus.UNDER_REVIEW))throw ClaimService.error(HttpStatus.FORBIDDEN,"Documents may be uploaded by the customer only for open claims");
        if(file.isEmpty()||file.getSize()>5*1024*1024)throw ClaimService.error(HttpStatus.BAD_REQUEST,"File must be between 1 byte and 5 MB");
        byte[] data=file.getBytes();String type=detect(data);
        if(type==null)throw ClaimService.error(HttpStatus.BAD_REQUEST,"Only PDF, JPEG and PNG documents are supported");
        String raw=Optional.ofNullable(file.getOriginalFilename()).orElse("document").replace('\\','/');
        String name=raw.substring(raw.lastIndexOf('/')+1).replaceAll("[^a-zA-Z0-9._ -]","_");
        if(name.isBlank())name="document";if(name.length()>150)name=name.substring(0,150);
        var d=new ClaimDocument();d.claimId=id;d.originalName=name;d.storageKey=UUID.randomUUID().toString();d.contentType=type;d.bytes=data.length;d.uploadedAt=Instant.now();
        Files.createDirectories(root);Path path=root.resolve(d.storageKey);Files.write(path,data,StandardOpenOption.CREATE_NEW);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCompletion(int status){if(status!=STATUS_COMMITTED)try{Files.deleteIfExists(path);}catch(IOException ignored){}}
        });
        service.docs.save(d);service.log(c,actor,"DOCUMENT_UPLOADED",name);return DocumentView.of(d);
    }
    @Transactional(readOnly=true) Download download(Jwt jwt,Long id,Long documentId){
        service.accessible(id,service.actor(jwt));
        var d=service.docs.findById(documentId).filter(x->x.claimId.equals(id)).orElseThrow(()->ClaimService.error(HttpStatus.NOT_FOUND,"Document not found"));
        var resource=new FileSystemResource(root.resolve(d.storageKey));
        if(!resource.exists())throw ClaimService.error(HttpStatus.NOT_FOUND,"Stored file missing");
        return new Download(d.originalName,d.contentType,resource);
    }
    record Download(String name,String type,Resource resource){}
    private String detect(byte[] b){
        if(b.length>=5&&b[0]=='%'&&b[1]=='P'&&b[2]=='D'&&b[3]=='F'&&b[4]=='-')return "application/pdf";
        if(b.length>=3&&(b[0]&255)==255&&(b[1]&255)==216&&(b[2]&255)==255)return "image/jpeg";
        if(b.length>=8&&(b[0]&255)==137&&b[1]=='P'&&b[2]=='N'&&b[3]=='G'&&b[4]==13&&b[5]==10&&b[6]==26&&b[7]==10)return "image/png";
        return null;
    }
}
