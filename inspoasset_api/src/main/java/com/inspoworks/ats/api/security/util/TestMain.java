package com.inspoworks.ats.api.security.util;

public class TestMain {

	public static void main(String[] args) {
		String ids="AS0001,AS0002,AS0003,AS0004,AS0005,AS0006,AS0007";
		System.out.println(getCommaSeparatedStringWithSingleQuote(ids));
	}
	private static String getCommaSeparatedStringWithSingleQuote(String ids) {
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
