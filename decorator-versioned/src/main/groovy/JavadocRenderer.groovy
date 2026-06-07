class JavadocRenderer {
    String render(String className) {
        return renderHeader(className) + renderBody(className)
    }
    // The method that will be called through the decorator is private -> failure trigger
    private String renderHeader(String className) { "<h1>${className}</h1>\n" }
    private String renderBody(String className)   { "<p>Generated docs for ${className}</p>\n" }
}
