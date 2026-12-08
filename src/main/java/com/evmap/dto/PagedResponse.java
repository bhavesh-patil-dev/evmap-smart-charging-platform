package com.evmap.dto;

import org.springframework.data.domain.Page;
import java.util.List;

public class PagedResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean last;

    public static <T> PagedResponse<T> from(Page<T> pageData) {
        PagedResponse<T> res = new PagedResponse<>();
        res.setContent(pageData.getContent());
        res.setPage(pageData.getNumber());
        res.setSize(pageData.getSize());
        res.setTotalElements(pageData.getTotalElements());
        res.setTotalPages(pageData.getTotalPages());
        res.setLast(pageData.isLast());
        return res;
    }

    public static <T> PagedResponse<T> of(List<T> content, int page, int size, long totalElements) {
        PagedResponse<T> res = new PagedResponse<>();
        res.setContent(content);
        res.setPage(page);
        res.setSize(size);
        res.setTotalElements(totalElements);
        int pages = size <= 0 ? 1 : (int) Math.ceil((double) totalElements / size);
        res.setTotalPages(Math.max(pages, 1));
        res.setLast(page + 1 >= res.getTotalPages());
        return res;
    }

    public List<T> getContent() { return content; }
    public void setContent(List<T> content) { this.content = content; }

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }

    public long getTotalElements() { return totalElements; }
    public void setTotalElements(long totalElements) { this.totalElements = totalElements; }

    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }

    public boolean isLast() { return last; }
    public void setLast(boolean last) { this.last = last; }
}
