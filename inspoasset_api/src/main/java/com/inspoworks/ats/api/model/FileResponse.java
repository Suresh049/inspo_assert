/**
 * 
 */
package com.inspoworks.ats.api.model;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class FileResponse {
	
    private String name;
    private String url;
    private String fileId;
    
    
    
    
	public FileResponse(String name, String url) {
		super();
		this.name = name;
		this.url = url;
	}
	
	   
		public FileResponse() {
			super();
		}
	
	public String getName() {
		return name;
	}
	public void setName(String name) {
		this.name = name;
	}
	public String getUrl() {
		return url;
	}
	public void setUrl(String url) {
		this.url = url;
	}
	public String getFileId() {
		return fileId;
	}
	public void setFileId(String fileId) {
		this.fileId = fileId;
	}

    
    	

	
}