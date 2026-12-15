/**
 * 
 */
package com.inspoworks.ats.api.contoller;

import java.io.FileInputStream;

/**
 * @author mavensi
 *
 */

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseRestController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.masters.model.Audit;
import com.inspoworks.ats.api.model.Asset;
import com.inspoworks.ats.api.model.File;
import com.inspoworks.ats.api.model.FileResponse;
import com.inspoworks.ats.api.service.FileStorageService;

@RestController
@RequestMapping("/rest/api/v1/files")  
public class FileController implements BaseRestController {

	private static final Logger logger = LoggerFactory.getLogger(FileController.class);

	@Autowired
	private FileStorageService fileStorageService;

	
	
	@RequestMapping(value = "/file/{fileId}", headers = "content-type=multipart/*", method = RequestMethod.DELETE)
	public Result<File> delete(@PathVariable String fileId) {
		return fileStorageService.removeFile(fileId);
	}

	
	
	// @RequestMapping(value = "/upload", headers = "content-type=multipart/*", method = RequestMethod.POST)
	// @ResponseBody
	// public Result<FileResponse> uploadFile(@RequestParam("file") MultipartFile file) {
	// 	return fileStorageService.storeFileInAws(file);
	// }
	
	
	@RequestMapping(value = "/localUpload", headers = "content-type=multipart/*", method = RequestMethod.POST)
	@ResponseBody
	public File localUpload(@RequestPart("file") MultipartFile file) {
		return fileStorageService.fileUpload(file,null,null);
	}
 

	@RequestMapping(value = "/document/upload", headers = "content-type=multipart/*", method = RequestMethod.POST)
	@ResponseBody
	public Result<FileResponse> documentFile(@RequestParam("file") MultipartFile file,
			@RequestParam("mappingId") String mappingId, @RequestParam("description") String description) {
		return fileStorageService.storeFile(file, mappingId, description);
	}

//    @RequestMapping(value = "/upload/prodcut-image", headers = "content-type=multipart/*", method = RequestMethod.POST)
//    @ResponseBody
//    public Result<FileResponse> uploadProductImage(@RequestParam("file") MultipartFile file, @RequestParam("productId") long productId) {
//    	return fileStorageService.storeFile(file);
//    }

	// @GetMapping("/download/{fileId}")
	// public ResponseEntity<Resource> download(@PathVariable String fileId, HttpServletRequest request) {
	// 	Optional<File> fileDetail = fileStorageService.findFileById(fileId);
	// 	if (fileDetail.isEmpty()) {
	// 		return ResponseEntity.notFound().build();
	// 	}

	// 	Resource resource = fileStorageService.loadFileFromS3(fileId);
	// 	if (resource == null) {
	// 		return ResponseEntity.notFound().build();
	// 	}

	// 	// Try to determine file's content type
	// 	String contentType = request.getServletContext().getMimeType(fileDetail.get().getFileName());

	// 	// Fallback to the default content type if type could not be determined
	// 	if (contentType == null) {
	// 		contentType = "application/octet-stream";
	// 	}

	// 	return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
	// 			.header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileDetail.get().getFileName() + "\"")
	// 			.body(resource);
	// }
	
	
	@PostMapping("/assetAttachment")
	public Result<Asset> assetAttachment(@RequestPart("files") List<MultipartFile> files , @RequestPart("data") Audit asset){
		return fileStorageService.uploadAuditAttachment(files , asset);
	}
		 

	@GetMapping("/downloadFile/{fileName:.+}")
	public ResponseEntity<Resource> downloadFile(@PathVariable String fileName, HttpServletRequest request) {
		// Load file as Resource
		Resource resource = fileStorageService.loadFileAsResource(fileName);

		// Try to determine file's content type
		String contentType = null;
		try {
			contentType = request.getServletContext().getMimeType(resource.getFile().getAbsolutePath());
		} catch (IOException ex) {
			logger.info(StringIteration.COULDNOTDETERMINEFILETYPE);
		}

		// Fallback to the default content type if type could not be determined
		if (contentType == null) {
			contentType = "application/octet-stream";
		}

		return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType))
				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
				.body(resource);
	}

	@PostMapping("/upload")
    @ResponseBody
    public Result<FileResponse> uploadFile(@RequestParam("file") MultipartFile file) {
        return fileStorageService.storeFileLocally(file);
    }
	@PostMapping("/multi/upload")
    @ResponseBody
    public Result<List<File>> multiUploadFile(@RequestParam("file") MultipartFile[] file) {
        return fileStorageService.multiStoreFileLocally(file);
    }
//    @GetMapping("/download/{fileId}")
//    public ResponseEntity<Resource> download(
//            @PathVariable String fileId,
//            HttpServletRequest request) {
//
//       
//        Optional<File> fileDetail = fileStorageService.findFileById(fileId);
//        if (fileDetail.isEmpty()) {
//            return ResponseEntity.notFound().build();
//        }
//
//      
//        Resource resource = fileStorageService.loadFileAsResource(fileId);
//        if (resource == null) {
//            return ResponseEntity.notFound().build();
//        }
//
//       
//        String contentType = request.getServletContext()
//                .getMimeType(fileDetail.get().getFileName());
//        if (contentType == null) {
//            contentType = "application/octet-stream";
//        }
//
//      
//        return ResponseEntity.ok()
//                .contentType(MediaType.parseMediaType(contentType))
//                .header(HttpHeaders.CONTENT_DISPOSITION,
//                        "inline; filename=\"" + fileDetail.get().getFileName() + "\"")
//                .body(resource);
//    }
	
//	@GetMapping("/download/{fileId}")
//	public void downloadFile(
//	        @PathVariable String fileId,
//	        HttpServletResponse response) throws IOException {
//
//	    Optional<File> fileDetail = fileStorageService.findFileById(fileId);
//
//	    if (fileDetail.isEmpty()) {
//	        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
//	        return;
//	    }
//
//	    File file = fileDetail.get();
//
//	    response.setContentType("application/octet-stream");
//	    response.setContentLengthLong(file.getSize()); // or file.length()
//	    response.setHeader(
//	            "Content-Disposition",
//	            "attachment; filename=\"" + file.getFileName() + "\"");
//
//	    try (InputStream in = new FileInputStream(file.getPath());
//	         OutputStream out = response.getOutputStream()) {
//
//	        byte[] buffer = new byte[8192];
//	        int bytesRead;
//
//	        while ((bytesRead = in.read(buffer)) != -1) {
//	            out.write(buffer, 0, bytesRead);
//	        }
//
//	        out.flush();
//	    }
//	}
	
	  @GetMapping("/download/{fileId}")
	  public Resource downloadFile(@PathVariable String fileId,HttpServletResponse response) {
		  Optional<File> fileDetail = fileStorageService.findFileById(fileId);
		  
		  	    if (fileDetail.isEmpty()) {
		  	        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
		  	        return null;
		  	    }
	        java.io.File dir = new java.io.File(fileDetail.get().getPath());
	        try{
	        if(dir.exists()){
	            Resource resource = new UrlResource(dir.toURI());
	            return resource;
	        } 
	        }catch (Exception e){
	            System.out.println(e.getMessage());
	            return null;
	        }
	        return null;
	    }
}