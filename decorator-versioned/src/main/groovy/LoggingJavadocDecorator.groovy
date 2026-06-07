// Decorator: @Delegate only delegates public methods (same for Groovy 4 and 5).
class LoggingJavadocDecorator {
    @Delegate JavadocRenderer renderer = new JavadocRenderer()
}
