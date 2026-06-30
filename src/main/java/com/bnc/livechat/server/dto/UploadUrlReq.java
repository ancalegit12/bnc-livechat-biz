package com.bnc.livechat.server.dto;

import java.io.Serializable;

public class UploadUrlReq implements Serializable {

	private static final long serialVersionUID = 107985873611778939L;

	/**
	 * http协议中 Content-Type文件类型
	 */
	private String contentType;

	/**
	 * 扩展名
	 */
	private String fileExt;

	/*
	 * 文件归类
	 */
	private String fileCategory;

	public String getContentType() {
		return contentType;
	}

	public void setContentType(String contentType) {
		this.contentType = contentType;
	}

	public String getFileExt() {
		return fileExt;
	}

	public void setFileExt(String fileExt) {
		this.fileExt = fileExt;
	}

	public String getFileCategory() {
		return fileCategory;
	}

	public void setFileCategory(String fileCategory) {
		this.fileCategory = fileCategory;
	}
}
