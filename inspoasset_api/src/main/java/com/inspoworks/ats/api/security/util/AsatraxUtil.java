package com.inspoworks.ats.api.security.util;

public class AsatraxUtil {
	
	public static String getCommaSeparatedStringWithSingleQuote(String ids) {
		String ids_singleQuote="";
		String[] idArr=ids.split(",");
		for(int i=0;i<=idArr.length-1;i++) {
			if(i<idArr.length-1) {
			ids_singleQuote+="'"+idArr[i]+"',";
			}else {
				ids_singleQuote+="'"+idArr[i]+"'";
			}
		}
		return ids_singleQuote;
	}

}
