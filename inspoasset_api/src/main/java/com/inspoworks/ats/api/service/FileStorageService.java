	/**
	 *
	 */
package com.inspoworks.ats.api.service;
	
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.DeleteObjectRequest;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.s3.model.PutObjectRequest;
import com.amazonaws.services.s3.model.S3Object;
import com.amazonaws.services.s3.model.S3ObjectInputStream;
import com.inspoworks.ats.api.base.constant.Constants;
import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.base.util.AWSUtil;
import com.inspoworks.ats.api.base.util.CommonUtil;
import com.inspoworks.ats.api.base.util.ConfigUtil;
import com.inspoworks.ats.api.masters.model.AssetAudit;
import com.inspoworks.ats.api.masters.model.Audit;
import com.inspoworks.ats.api.masters.repository.AssetAuditRepository;
import com.inspoworks.ats.api.masters.repository.AuditRepository;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.model.FileResponse;
import com.inspoworks.ats.api.repository.FileRepository;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.repository.UserRepository;
import com.inspoworks.ats.api.security.util.SecurityUtil;

import lombok.extern.slf4j.Slf4j;
	
	/**
	 * @author inspoworks
	 *
	 * Handles file storage for both local (Tomcat) and AWS S3 backends.
	 *
	 * ┌─────────────────────────────────────────────────────────────┐
	 * │  application.properties controls the active backend:        │
	 * │                                                             │
	 * │    storage.backend=S3      →  uploads go to AWS S3          │
	 * │    storage.backend=LOCAL   →  uploads go to Tomcat disk     │
	 * │                                                             │
	 * │  Default is LOCAL (works with no AWS config at all).        │
	 * └─────────────────────────────────────────────────────────────┘
	 *
	 * At upload time the chosen backend is persisted as storageType
	 * on the File entity ("S3" | "LOCAL").  The download router
	 * (loadFile) reads that persisted value — so switching the
	 * property mid-deployment never breaks existing download links.
	 */
	@Slf4j
	@Service
	public class FileStorageService {
	
	    // -----------------------------------------------------------------------
	    // Storage-type constants  — used in Java only, NOT in .properties
	    // -----------------------------------------------------------------------
	    public static final String STORAGE_S3    = "S3";
	    public static final String STORAGE_LOCAL = "LOCAL";
	
	    // -----------------------------------------------------------------------
	    // *** Injected from application.properties ***
	    //
	    //   storage.backend=S3      → AWS S3
	    //   storage.backend=LOCAL   → Tomcat filesystem  (default)
	    //
	    //   Can also be overridden per environment with env var STORAGE_BACKEND.
	    // -----------------------------------------------------------------------
	    @Value("${storage.backend}")
	    private String activeBackend;
	    @Value("${config.file.url}")
	    private String fileUrl;
	 
	
	    // -----------------------------------------------------------------------
	    // Other injected config
	    // -----------------------------------------------------------------------
	    private Path fileStorageLocation;
	    private final Logger logger = LogManager.getLogger(FileStorageService.class);
	
	    @Autowired(required = false)
	    private AmazonS3 amazonS3;
	
	    @Value("${aws.s3.region}")
	    private String region;
	
	    @Value("${aws.s3.bucket}")
	    private String bucketName;

		@Value("${file.upload.dir}")
		private String uploadDir;

	
	    @Autowired
	    private FileRepository fileRepository;
	
	    @Autowired
	    private AssetService assetService;
	
	    @Autowired
	    private AuditRepository auditRepository;
	
	    @Autowired
	    private UserRepository userRepository;
	
	    @Autowired
	    private AssetAuditRepository assetAuditRepository;
	
	    @Value("${config.file.path}")
	    private String filePath;
	
	    @Value("${mobile.path}")
	    private String mobilePath;
	
	
	    // =======================================================================
	    // PUBLIC UPLOAD API — single entry point, backend chosen by property
	    // =======================================================================
	
	    /**
	     * Upload a file with optional mappingId + description.
	     *
	     * The backend is chosen automatically from application.properties:
	     *   storage.backend=S3    → AWS S3
	     *   storage.backend=LOCAL → Tomcat filesystem
	     *
	     * Controllers should call THIS method instead of storeFile() or
	     * storeFileInAws() directly.
	     */
	    public Result<FileResponse> uploadFile(MultipartFile file, String mappingId, String description) {
	        if ("S3".equalsIgnoreCase(activeBackend)) {
	            logger.info("uploadFile: routing to S3  (storage.backend={})", activeBackend);
	            return storeFileInAws(file, mappingId, description);
	        }
	        logger.info("uploadFile: routing to LOCAL (storage.backend={})", activeBackend);
	        return storeFile(file, mappingId, description);
	    }
	
	    /** Convenience overload — no mappingId / description. */
	    public Result<FileResponse> uploadFile(MultipartFile file) {
	        return uploadFile(file, null, null);
	    }
	
	   
	
	    // =======================================================================
	    // UPLOAD — LOCAL (Tomcat)
	    // =======================================================================
	
	    /**
	     * Saves the file to the local Tomcat filesystem.
	     * Sets storageType = "LOCAL" so the download router works correctly.
	     *
	     * Prefer uploadFile() in controllers; call this only when you explicitly
	     * need to force a local upload regardless of the property.
	     */
	    public Result<FileResponse> storeFile(MultipartFile file, String mappingId, String description) {
	    	
	    	if ("S3".equalsIgnoreCase(activeBackend)) {
	            logger.info("uploadFile: routing to S3  (storage.backend={})", activeBackend);
	            return storeFileInAws(file, mappingId, description);
	        }
	
	        Result<FileResponse> result       = new Result<>();
	        FileResponse         fileResponse = new FileResponse();
	
	        try {
	            if (file == null || file.isEmpty()) {
	                result.setCode("1111");
	                result.setMessage("File should not be empty");
	                return result;
	            }
	             fileUpload1(file, mappingId, description);
//	            String fileName = StringUtils.cleanPath(file.getOriginalFilename());
//	
//	            if (this.fileStorageLocation == null) {
//	                this.fileStorageLocation = Paths.get(ConfigUtil.getPath()).toAbsolutePath().normalize();
//	                Files.createDirectories(this.fileStorageLocation);
//	            }
//	
//	            Path targetLocation = this.fileStorageLocation.resolve(fileName);
//	            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
//	
//	            String fileId = UUID.randomUUID().toString();
//	
//	            File f = new File();
//	            f.setFileId(fileId);
//	            f.setFileName(fileName);
//	            f.setPath(this.fileStorageLocation.toString() + java.io.File.separator);
//	            f.setUrl(buildDownloadUrl(fileId));
//	           
//	            String[] parts = fileName.split("[.]");
//	            if (parts.length > 0) {
//	                f.setFileType(parts[parts.length - 1]);
//	            }
//	
//	            f.setDescription(description);
//	            f.setMappingId(mappingId);
//	            CommonUtil.setCreatedOn(f);
//	            fileRepository.save(f);
//	
//	            fileResponse.setFileId(fileId);
	            result.setCode("0000");
	            result.setMessage("Successfully Uploaded");
	            result.setData(fileResponse);
	
	        } catch (Exception ex) {
	            result.setCode("1111");
	            result.setMessage("Error while uploading file to local storage");
	            logger.error("storeFile (LOCAL) error", ex);
	        }
	
	        return result;
	    }
	
	
	    // =======================================================================
	    // UPLOAD — AWS S3
	    // =======================================================================
	
	    /**
	     * Uploads the file to AWS S3.
	     * Sets storageType = "S3" so the download router works correctly.
	     *
	     * Prefer uploadFile() in controllers; call this only when you explicitly
	     * need to force an S3 upload regardless of the property.
	     */
	    public Result<FileResponse> storeFileInAws(MultipartFile multipartFile, String mappingId, String description) {
	
	        Result<FileResponse> result       = new Result<>();
	        FileResponse         fileResponse = new FileResponse();
	
	        try {
	            User   user   = resolveCurrentUser();
	            String fileId = UUID.randomUUID().toString();
	
	            ObjectMetadata data = new ObjectMetadata();
	            data.setContentType(multipartFile.getContentType());
	            data.setContentLength(multipartFile.getSize());
	
	            // Organise objects under a per-user prefix when authenticated
	            String key = (user != null) ? user.getUserId() + "/" + fileId : fileId;
	
	            PutObjectRequest putRequest =
	                    new PutObjectRequest(ConfigUtil.getS3Bucket(), key,
	                                         multipartFile.getInputStream(), data);
	            AWSUtil.getAWSS3Clint().putObject(putRequest);
	
	            File file = new File();
	            file.setFileId(fileId);
	            file.setKey(key);
	            file.setFileName(StringUtils.cleanPath(multipartFile.getOriginalFilename()));
	            file.setUrl("https://" + bucketName + ".s3." + region + ".amazonaws.com/" + key);
	            file.setDescription(description);
	            file.setMappingId(mappingId);
	            CommonUtil.setCreatedOn(file);
	
	            try {
	                fileRepository.save(file);
	            } catch (Exception dbEx) {
	                result.setCode("1111");
	                result.setMessage("Uploaded to S3 but failed to save file metadata");
	                logger.error("storeFileInAws: S3 upload ok but DB save failed", dbEx);
	                return result;
	            }
	
	            fileResponse.setFileId(fileId);
	            result.setCode("0000");
	            result.setMessage("Successfully Uploaded");
	            result.setData(fileResponse);
	
	        } catch (Exception ex) {
	            result.setCode("1111");
	            result.setMessage("Error while uploading file to S3");
	            logger.error("storeFileInAws error", ex);
	        }
	
	        return result;
	    }
	
	    /** Convenience overload — no mappingId / description. */
	    public Result<FileResponse> storeFileInAws(MultipartFile multipartFile) {
	    	Result<FileResponse> result =new Result<>();
	    	if("S3".equalsIgnoreCase(activeBackend)) {
	    		return storeFileInAws(multipartFile, null, null);	
	    	}else {
	    		File file =fileUpload(multipartFile, null, null);
	    		if(file != null) {
	    			
	    			FileResponse fileResponse=new FileResponse();
	    			 fileResponse.setFileId(file.getFileId());
	    			 fileResponse.setName(file.getFileName());
	    			 fileResponse.setUrl(file.getUrl());
	 	            result.setCode("0000");
	 	            result.setMessage("Successfully Uploaded");
	 	            result.setData(fileResponse);
	 	           return result;
	    		}else {
	    			 result.setCode("1111");
		 	            result.setMessage("Error while uploading file to S3");
		 	            result.setData(null);
		 	           return result;
	    		}
	    		 
	    	}
	        
	    }
	
	public FileResponse getFileById(String fileId) {
    // fetch from your File repository by fileId
    File file = fileRepository.findByFileId(fileId);
    if (file != null) {
        FileResponse fileResponse = new FileResponse();
        fileResponse.setFileId(file.getFileId());
        fileResponse.setName(file.getFileName());
        fileResponse.setUrl(file.getUrl());
        return fileResponse;
    }
    return null;
}
	    // =======================================================================
	    // DOWNLOAD — UNIFIED ROUTER  ← always use this in controllers
	    // =======================================================================
	
	    /**
	     * Routes the download to S3 or LOCAL based on the storageType that was
	     * persisted when the file was uploaded.  This is completely independent
	     * of the current storage.backend property value, so existing download
	     * links keep working after a backend switch.
	     *
	     * Controller usage:
	     *   Resource resource = fileStorageService.loadFile(fileId);
	     */
	    public Resource loadFile(String fileId) {
	        Optional<File> option = fileRepository.findById(fileId);
	
	        if (option.isEmpty()) {
	            logger.warn("loadFile: no DB record for fileId={}", fileId);
	            return null;
	        }
	
	        File   f           = option.get();
	//        String storageType = f.getStorageType();
	//
	        if ("S3".equalsIgnoreCase(activeBackend)) {
	            logger.info("loadFile: → S3 for fileId={}", fileId);
	            return loadFileFromS3Internal(f);
	        }else {
	        	 logger.info("loadFile: → LOCAL for fileId={}", fileId);
		            return loadFileFromLocalInternal(f);
	        }
	
	     
	        // Fallback for rows that predate the storageType column
//	        logger.warn("loadFile: storageType missing for fileId={}, guessing from key", fileId);
//	        if (f.getKey() != null && !f.getKey().isBlank()) {
//	            return loadFileFromS3Internal(f);
//	        }
//	        return loadFileFromLocalInternal(f);
	    }
	
	
	    // =======================================================================
	    // DOWNLOAD — S3 (internal + public legacy)
	    // =======================================================================
	
	    private Resource loadFileFromS3Internal(File f) {
	        try {
	            if (f.getKey() == null || f.getKey().isBlank()) {
	                logger.error("loadFileFromS3: key is blank for fileId={}", f.getFileId());
	                return null;
	            }
	            S3Object            s3object    = AWSUtil.getAWSS3Clint().getObject(ConfigUtil.getS3Bucket(), f.getKey());
	            S3ObjectInputStream inputStream = s3object.getObjectContent();
	            return new InputStreamResource(inputStream);
	        } catch (Exception ex) {
	            logger.error("loadFileFromS3: error for fileId={}", f.getFileId(), ex);
	            return null;
	        }
	    }
	
	    /** Public S3 loader — prefer loadFile() in new code. */
	    public Resource loadFileFromS3(String fileId) {
	        Optional<File> option = fileRepository.findById(fileId);
	        if (option.isEmpty()) {
	            logger.warn("loadFileFromS3: no record for fileId={}", fileId);
	            return null;
	        }
	        return loadFileFromS3Internal(option.get());
	    }
	
	    /** Returns the raw S3Object for controllers that need S3 metadata (e.g. Content-Type). */
	    public S3Object loadS3ObjectByKey(String key) {
	        try {
	            if (key == null || key.isBlank()) return null;
	            return AWSUtil.getAWSS3Clint().getObject(ConfigUtil.getS3Bucket(), key);
	        } catch (Exception ex) {
	            logger.error("loadS3ObjectByKey: error for key={}", key, ex);
	            return null;
	        }
	    }
	
	
	    // =======================================================================
	    // DOWNLOAD — LOCAL (internal + public legacy)
	    // =======================================================================
	
	    private Resource loadFileFromLocalInternal(File f) {
	        try {
	            // Use path stored at upload time; fall back to ConfigUtil
	            String dir = (f.getPath() != null && !f.getPath().isBlank())
	                    ? f.getPath()
	                    : ConfigUtil.getPath();
	
	            if (!dir.endsWith(java.io.File.separator) && !dir.endsWith("/")) {
	                dir = dir + java.io.File.separator;
	            }
	
	            java.io.File physicalFile = new java.io.File(dir + f.getFileName());
	
	            if (!physicalFile.exists()) {
	                logger.error("loadFileFromLocal: not found on disk: {}", physicalFile.getAbsolutePath());
	                return null;
	            }
	
	            return new InputStreamResource(new FileInputStream(physicalFile));
	
	        } catch (Exception ex) {
	            logger.error("loadFileFromLocal: error for fileId={}", f.getFileId(), ex);
	            return null;
	        }
	    }
	
	    /** Public local loader — prefer loadFile() in new code. */
	    public Resource loadFileFromLocal(String fileId) {
	        Optional<File> option = fileRepository.findById(fileId);
	        if (option.isEmpty()) {
	            logger.warn("loadFileFromLocal: no record for fileId={}", fileId);
	            return null;
	        }
	        return loadFileFromLocalInternal(option.get());
	    }
	
	    /** Loads by filename from the default local directory (legacy controllers). */
	    // public Resource loadFileAsResource(String fileName) {
	    //     try {
	    //         if (this.fileStorageLocation == null) {
	    //             this.fileStorageLocation = Paths.get(ConfigUtil.getPath()).toAbsolutePath().normalize();
	    //             Files.createDirectories(this.fileStorageLocation);
	    //         }
	    //         Path     target = this.fileStorageLocation.resolve(fileName).normalize();
	    //         Resource res    = new UrlResource(target.toUri());
	    //         if (res.exists()) return res;
	    //         throw new FileNotFoundException("File not found: " + fileName);
	    //     } catch (Exception ex) {
	    //         logger.error("loadFileAsResource: error for fileName={}", fileName, ex);
	    //         return null;
	    //     }
	    // }
	
	    /** Loads by filename from an explicit directory (legacy controllers). */
	    public Resource loadFileAsResource(String fileName, Path storageLocation) {
	        try {
	            Path     target = storageLocation.resolve(fileName).normalize();
	            Resource res    = new UrlResource(target.toUri());
	            if (res.exists()) return res;
	            throw new FileNotFoundException("File not found: " + fileName);
	        } catch (Exception ex) {
	            logger.error("loadFileAsResource(path): error for fileName={}", fileName, ex);
	            return null;
	        }
	    }
	
	
	    // =======================================================================
	    // DELETE
	    // =======================================================================
	
//	    public Result<File> removeFile(String fileId) {
//	        Result<File> result = new Result<>();
//	        try {
//	            fileRepository.deleteById(fileId);
//	            result.setCode("0000");
//	        } catch (Exception e) {
//	            result.setCode("1111");
//	            logger.error("removeFile: error for fileId={}", fileId, e);
//	        }
//	        return result;
//	    }
//	
	    public Result<File> removeFile(String fileId) {
	        Result<File> result = new Result<>();

	        try {
	            Optional<File> fileOpt = fileRepository.findById(fileId);

	            if (fileOpt.isEmpty()) {
	                result.setCode("1111");
	                result.setMessage("File not found");
	                return result;
	            }

	            File file = fileOpt.get();

	            // Local File Delete
	            if (file.getPath() != null && file.getFileName() != null) {

	                Path filePath = Paths.get(file.getPath());

	                // path folder-a save pannirundha
	                if (Files.isDirectory(filePath)) {
	                    filePath = filePath.resolve(file.getFileName());
	                }

	                Files.deleteIfExists(filePath);
	            }

	            // S3 Delete
	            if (file.getKey() != null && !file.getKey().isBlank()) {
	                AWSUtil.getAWSS3Clint()
	                       .deleteObject(bucketName, file.getKey());
	            }

	            // DB Delete
	            fileRepository.delete(file);

	            result.setCode("0000");
	            result.setMessage("File deleted successfully");

	        } catch (Exception e) {
	            logger.error("removeFile error", e);
	            result.setCode("1111");
	            result.setMessage("Error while deleting file");
	        }

	        return result;
	    }
	    public String deleteFileFromBucket(String key) {
	        amazonS3.deleteObject(new DeleteObjectRequest(bucketName, key));
	        return "Deletion Successful";
	    }
	
	
	    // =======================================================================
	    // AUDIT ATTACHMENT UPLOAD
	    // =======================================================================
	
	    public Result<Asset> uploadAuditAttachment(List<MultipartFile> files, Audit audit) {
	
	        Result<Asset>      result       = new Result<>();
	        List<String>       fileIds      = new ArrayList<>();
	        List<FileResponse> fileResponse = new ArrayList<>();
	        Asset              asset        = null;
	
	        if (audit.getAssetId() == null || audit.getAuditId() == null) {
	            result.setMessage("AssetId and AuditId required");
	            result.setCode(StringIteration.ERROR_CODE1);
	            result.setData(null);
	            return result;
	        }
	
	        try {
	            if (!files.isEmpty()) {
	                for (MultipartFile multipartFile : files) {
	
	                    String fileId = CommonUtil.getID();
	                    String key    = audit.getAssetId() + "-" + fileId;
	
	                    asset = assetService.findById(audit.getAssetId());
	                    fileIds.add(key);
	                    fileUpload(multipartFile, key, fileResponse);
	
	                    Audit audits = auditRepository.findByAssetIdAndAuditId(
	                            audit.getAssetId(), audit.getAuditId());
	                    audits.setNotes(audit.getNotes());
	
	                    if (!fileIds.isEmpty()) {
	                        String finalAttachedFiles = String.join(",", fileIds);
	                        logger.info("ATTACHED_FILES: {}", finalAttachedFiles);
	                        audits.setAttachments(finalAttachedFiles);
	                        audits.setStatus(Constants.SCANNED);
	
	                        List<Audit> updateAudit = auditRepository.findByAuditId(audit.getAuditId());
	
	                        if (!updateAudit.isEmpty()) {
	                            boolean isAllScanned = updateAudit.stream()
	                                    .allMatch(c -> c.getStatus().equalsIgnoreCase(Constants.SCANNED));
	
	                            if (isAllScanned) {
	                                Optional<AssetAudit> assetAudits =
	                                        assetAuditRepository.findById(audit.getAuditId());
	                                if (assetAudits.isPresent()) {
	                                    AssetAudit assetAdt = assetAudits.get();
	                                    assetAdt.setAuditStatus(Constants.COMPLETED);
	                                    assetAuditRepository.save(assetAdt);
	                                }
	                            }
	                        }
	
	                        auditRepository.save(audits);
	                    }
	
	                    if (asset != null) {
	                        asset.setFiles(fileResponse);
	                    }
	                }
	            }
	
	            result.setCode("0000");
	            result.setMessage("Successfully Uploaded");
	            result.setData(asset);
	
	        } catch (Exception ex) {
	            result.setCode("1111");
	            result.setMessage("Error while uploading attachment");
	            logger.error("uploadAuditAttachment error", ex);
	        }
	
	        return result;
	    }
	
	
	    // =======================================================================
	    // HELPERS
	    // =======================================================================
	
	    /**
	     * Low-level local file save + DB persist used by uploadAuditAttachment().
	     * storageType is always LOCAL here.
	     */

	    public File fileUpload(MultipartFile file, String key, List<FileResponse> fileResponse) {
	        try {
	            String fileName = StringUtils.cleanPath(file.getOriginalFilename());
	
	            java.io.File dir = new java.io.File(filePath).getAbsoluteFile();
	            System.err.println("Resolved directory: " + dir.getAbsolutePath());
	
	            if (!dir.exists()) {
	                boolean created = dir.mkdirs();
	                if (!created) {
	                    throw new IOException("Failed to create directory: " + dir.getAbsolutePath());
	                }
	                System.out.println("Directory created: " + dir.getAbsolutePath());
	            }
	
	            Path targetPath = new java.io.File(dir, fileName).toPath();
	            System.err.println("Writing file to: " + targetPath.toAbsolutePath());
	
	            // ✅ Use InputStream-based copy — works reliably in Tomcat 10+
	            try (InputStream inputStream = file.getInputStream()) {
	                long bytesWritten = Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
	                System.out.println("File written, bytes: " + bytesWritten);
	
	                if (bytesWritten == 0) {
	                    System.err.println("WARNING: 0 bytes written — file may be empty or already consumed");
	                }
	            } catch (IOException e) {
	                logger.error("fileUpload: copy failed for file={}", fileName, e);
	                throw e;
	            }
	
	            File fileDetail = new File();
	            
	            fileDetail.setFileId(UUID.randomUUID().toString());
	            fileDetail.setFileName(fileName);
	            fileDetail.setPath(dir.getAbsolutePath() + java.io.File.separator);
	            fileDetail.setUrl(fileUrl + fileName);
	            fileDetail.setSize(dir.length());
	            String[] parts = fileName.split("[.]");
	            if (parts.length > 0) {
	            	fileDetail.setFileType(parts[parts.length - 1]);
	            }
	            if (fileResponse != null) {
	                fileResponse.add(new FileResponse(null, fileDetail.getUrl()));
	            }
	            
	            fileDetail.setMappingId(key);
	            CommonUtil.setCreatedOn(fileDetail);
	            fileRepository.save(fileDetail);
	            return fileDetail;
	
	        } catch (Exception e) {
	            logger.error("fileUpload: error", e);
	            return null;
	        }
	    }
	    
	    public Result<FileResponse> fileUpload1(MultipartFile file, String key,String description) {
	    	Result<FileResponse> fileResponse = new Result<>();
	        try {
	            String fileName = StringUtils.cleanPath(file.getOriginalFilename());
	
	            java.io.File dir = new java.io.File(filePath).getAbsoluteFile();
	            
	
	            if (!dir.exists()) {
	                boolean created = dir.mkdirs();
	                if (!created) {
	                	 fileResponse.setCode("1111");
				        	fileResponse.setMessage("Failed to create directory: " + dir.getAbsolutePath());
				            
			                logger.error("Failed to create directory: " + dir.getAbsolutePath());
			               return fileResponse ;
	                  //  throw new IOException("Failed to create directory: " + dir.getAbsolutePath());
	                }
	                System.out.println("Directory created: " + dir.getAbsolutePath());
	            }
	
	            Path targetPath = new java.io.File(dir, fileName).toPath();
	           
	
	            // ✅ Use InputStream-based copy — works reliably in Tomcat 10+
	            try (InputStream inputStream = file.getInputStream()) {
	                long bytesWritten = Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
	            
	
	                if (bytesWritten == 0) {
	                    
	                    fileResponse.setCode("1111");
			        	fileResponse.setMessage("WARNING: 0 bytes written — file may be empty or already consumed");
			            
		                logger.error("WARNING: 0 bytes written — file may be empty or already consumed");
		               return fileResponse ;
	                }
	            } catch (IOException e) {
	            	fileResponse.setCode("1111");
		        	fileResponse.setMessage("fileUpload: copy failed for file={}"+ fileName + e);
		            
	                logger.error("fileUpload: copy failed for file={}", fileName, e);
	               return fileResponse ;
	            }
	
	            File fileDetail = new File();
	            fileDetail.setFileId(UUID.randomUUID().toString());
	            fileDetail.setFileName(fileName);
	            fileDetail.setPath(dir.getAbsolutePath() + java.io.File.separator);
	            fileDetail.setUrl(fileUrl + fileName);
	            fileDetail.setSize(dir.length());
           
	            String[] parts = fileName.split("[.]");
	            if (parts.length > 0) {
	            	fileDetail.setFileType(parts[parts.length - 1]);
	            }

	            fileDetail.setDescription(description);
	            fileDetail.setMappingId(key);
	            CommonUtil.setCreatedOn(fileDetail);
	            fileRepository.save(fileDetail);
	            FileResponse response=new FileResponse();
	            response.setFileId(fileDetail.getFileId());
	            response.setName(fileDetail.getFileName());
	            response.setUrl(fileDetail.getUrl());
	            fileResponse.setCode("0000");
	            fileResponse.setMessage("Successfully Uploaded");
	           
	            return fileResponse;
	
	        } catch (Exception e) {
	        	fileResponse.setCode("1111");
	        	fileResponse.setMessage("Error while uploading attachment");
	            logger.error("upload error", e);
	        }
	        return fileResponse;
	    }
	 public List<FileResponse> getFileResponse(String[] ids) {
	        List<FileResponse> response = new ArrayList<>();
	        for (String fileId : ids) {
	            Optional<File> file = fileRepository.findById(fileId);
	            file.ifPresent(f -> response.add(new FileResponse(f.getFileName(), f.getUrl())));
	        }
	        return response;
	    }
	
	    // public Optional<File> findFileById(String fileId) {
	    //     return fileRepository.findById(fileId);
	    // }
	
	    // -----------------------------------------------------------------------
	    // Private utilities
	    // -----------------------------------------------------------------------
	
	    private User resolveCurrentUser() {
	        try {
	            String username = SecurityUtil.getUserName();
	            if (username == null || username.isBlank()) return null;
	            return userRepository.findByEmail(username);
	        } catch (Exception ex) {
	            logger.warn("resolveCurrentUser: unable to resolve authenticated user", ex);
	            return null;
	        }
	    }
	
	    private String buildDownloadUrl(String fileId) {
	        try {
	            return ServletUriComponentsBuilder.fromCurrentContextPath()
	                    .path("/rest/api/v1/download/{fileId}")
	                    .buildAndExpand(fileId)
	                    .toUriString();
	        } catch (Exception ex) {
	            String appLink = ConfigUtil.getAppLink();
	            if (appLink == null || appLink.isBlank()) {
	                return "/rest/api/v1/download/" + fileId;
	            }
	            return appLink + "/rest/api/v1/download/" + fileId;
	        }
	    }

		 /** Store an image file and return its public URL. */
    public String storeImage(MultipartFile file, String subDir) {
        return store(file, subDir);
    }
 
    /** Store any file and return its public URL. */
    public String storeFile(MultipartFile file, String subDir) {
        return store(file, subDir);
    }
 
    private String store(MultipartFile file, String subDir) {
        try {
            String originalName = sanitize(file.getOriginalFilename());
            String extension    = getExtension(originalName);
            String storedName   = UUID.randomUUID() + extension;
 
            Path dir = Paths.get(filePath, subDir);
            Files.createDirectories(dir);
 
            Path target = dir.resolve(storedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
 
            String url = fileUrl + "/" + subDir + "/" + storedName;
            // log.debug("Stored file: {} → {}", originalName, url);
            return url;
 
        } catch (IOException e) {
            // log.error("Failed to store file: {}", file.getOriginalFilename(), e);
            throw new RuntimeException("Could not store file: " + e.getMessage(), e);
        }
    }
 
    private String sanitize(String name) {
        if (name == null || name.isBlank()) return "file";
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
 
    private String getExtension(String name) {
        if (name == null) return "";
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot) : "";
    }

	    public Result<FileResponse> storeFileLocally(MultipartFile multipartFile) {
        Result<FileResponse> result = new Result<>();
        try {
            
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

       
            String fileId = UUID.randomUUID().toString();
            String originalName = StringUtils.cleanPath(multipartFile.getOriginalFilename());
            String storedName = fileId + "_" + originalName;

           
            Path targetPath = uploadPath.resolve(storedName);
            Files.copy(multipartFile.getInputStream(), targetPath,
                    StandardCopyOption.REPLACE_EXISTING);

           
            File file = new File();
            file.setFileId(fileId);
            file.setFileName(originalName);
            file.setFileType(multipartFile.getContentType());
            file.setSize(multipartFile.getSize());
            file.setPath(targetPath.toString());   // full disk path
            file.setUrl("/download/" + fileId);    // download URL
            fileRepository.save(file);

           
            FileResponse fileResponse = new FileResponse();
            fileResponse.setFileId(fileId);
            fileResponse.setName(originalName);
            fileResponse.setUrl(file.getUrl());

            result.setCode("0000");
            result.setMessage("Successfully Uploaded");
            result.setData(fileResponse);

        } catch (Exception e) {
            result.setCode("1111");
            result.setMessage("Error while uploading file: " + e.getMessage());
            result.setData(null);
        }
        return result;
    }
	    public Result<List<File>> multiStoreFileLocally(MultipartFile[] multipartFile) {
	        Result<List<File>> result = new Result<>();
	        List<File> responseList= new ArrayList<>();
	        try {
	            
	        	if(multipartFile != null) {
	        		for (MultipartFile multipartFile2 : multipartFile) {
						
					
	            Path uploadPath = Paths.get(uploadDir);
	            if (!Files.exists(uploadPath)) {
	                Files.createDirectories(uploadPath);
	            }

	       
	            String fileId = UUID.randomUUID().toString();
	            String originalName = StringUtils.cleanPath(multipartFile2.getOriginalFilename());
	            String storedName = fileId + "_" + originalName;

	           
	            Path targetPath = uploadPath.resolve(storedName);
	            Files.copy(multipartFile2.getInputStream(), targetPath,
	                    StandardCopyOption.REPLACE_EXISTING);

	           
	            File file = new File();
	            file.setFileId(fileId);
	            file.setFileName(originalName);
	            file.setFileType(multipartFile2.getContentType());
	            file.setSize(multipartFile2.getSize());
	            file.setPath(targetPath.toString());   // full disk path
	            file.setUrl("/download/" + fileId);    // download URL
	            fileRepository.save(file);

	            responseList.add(file);
	        	}
	        	}
	            result.setCode("0000");
	            result.setMessage("Successfully Uploaded");
	            result.setData(responseList);

	        } catch (Exception e) {
	            result.setCode("1111");
	            result.setMessage("Error while uploading file: " + e.getMessage());
	            result.setData(null);
	        }
	        return result;
	    }

    public Resource loadFileAsResource(String fileId) {
        try {
            Optional<File> fileOpt = fileRepository.findById(fileId);
            if (fileOpt.isEmpty()) return null;

            Path filePath = Paths.get(fileOpt.get().getPath());
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public Optional<File> findFileById(String fileId) {
        return fileRepository.findById(fileId);
    }

}
	