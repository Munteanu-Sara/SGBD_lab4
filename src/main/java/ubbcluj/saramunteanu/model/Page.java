package ubbcluj.saramunteanu.model;

import java.util.List;

public class Page<T> {
    private final List<T> content;
    private final int pageNumber;
    private final int pageSize;
    private final long totalElements;
    private final Long lastId;

    public Page(List<T> content, int pageNumber, int pageSize, long totalElements) {
        this(content, pageNumber, pageSize, totalElements, null);
    }

    public Page(List<T> content, int pageSize) {
        this(content, -1, pageSize, content.size(), null);
    }

    public Page(List<T> content, int pageNumber, int pageSize, long totalElements, Long lastId) {
        this.content = content;
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
        this.totalElements = totalElements;
        this.lastId = lastId;
    }

    public List<T> content() {
        return content;
    }

    public int pageNumber() {
        return pageNumber;
    }

    public int pageSize() {
        return pageSize;
    }

    public long totalElements() {
        return totalElements;
    }

    public Long lastId() {
        return lastId;
    }

    public int totalPages() {
        if (pageSize <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) totalElements / pageSize);
    }
}
