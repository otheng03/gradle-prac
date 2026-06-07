class Main {
    static void main(String[] args) {
        println "[decorator-versioned] Groovy runtime: ${GroovySystem.version}"

        def decorator = new LoggingJavadocDecorator()

        println '=== public render() via decorator ==='
        println decorator.render('Calculator')

        println '=== private renderHeader() via decorator ==='
        println decorator.renderHeader('Calculator')   // <- private -> MissingMethodException
    }
}
