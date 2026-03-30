package com.sentinelcd.gitintegration.dto;

import java.util.List;

public class RepoFilePageResponse {

  private List<RepoFileResponse> content;
  private long totalElements;
  private int totalPages;
  private int page;
  private int size;

  public List<RepoFileResponse> getContent() {
    return content;
  }

  public void setContent(List<RepoFileResponse> content) {
    this.content = content;
  }

  public long getTotalElements() {
    return totalElements;
  }

  public void setTotalElements(long totalElements) {
    this.totalElements = totalElements;
  }

  public int getTotalPages() {
    return totalPages;
  }

  public void setTotalPages(int totalPages) {
    this.totalPages = totalPages;
  }

  public int getPage() {
    return page;
  }

  public void setPage(int page) {
    this.page = page;
  }

  public int getSize() {
    return size;
  }

  public void setSize(int size) {
    this.size = size;
  }
}
