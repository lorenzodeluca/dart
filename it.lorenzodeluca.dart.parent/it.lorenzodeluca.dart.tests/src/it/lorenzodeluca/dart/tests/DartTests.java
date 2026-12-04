//TODO: add to the tests all the examples I find on the official dart tutorials for all the language functions

package it.lorenzodeluca.dart.tests;

import com.google.inject.Inject;
import it.lorenzodeluca.dart.dart.*;
import org.eclipse.xtext.testing.InjectWith;
import it.lorenzodeluca.dart.tests.DartInjectorProvider;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.eclipse.xtext.testing.util.ParseHelper;
import org.eclipse.xtext.util.EmfFormatter;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import it.lorenzodeluca.dart.dart.*;

@ExtendWith(InjectionExtension.class)
@InjectWith(DartInjectorProvider.class)
public class DartTests {

    @Inject
    private ParseHelper<DartFile> parseHelper;

    // =========================================================================
    // HELPER
    // =========================================================================

    private LibraryDeclaration parseLibrary(String code) throws Exception {
        DartFile result = parseHelper.parse(code);
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.eResource().getErrors().isEmpty(),
            "Parser errors: " + result.eResource().getErrors());
        Assertions.assertInstanceOf(LibraryDeclaration.class, result);
        return (LibraryDeclaration) result;
    }

    // =========================================================================
    // 8. VARIABLES
    // =========================================================================

    @Test
    void testSimpleVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("String foo;");
        Assertions.assertEquals(1, lib.getDeclarations().size());
        TopLevelDeclaration decl = lib.getDeclarations().get(0);
        Assertions.assertInstanceOf(VariableDeclaration.class, decl);
        VariableDeclaration varDecl = (VariableDeclaration) decl;
        Assertions.assertEquals("foo", varDecl.getVariables().get(0).getName());
        Assertions.assertEquals("String", ((TypeNotFunction) varDecl.getType()).getName().getName());
    }

    @Test
    void testLateVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("late String foo;");
        VariableDeclaration varDecl = (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(varDecl.isLate());
        Assertions.assertEquals("foo", varDecl.getVariables().get(0).getName());
    }

    @Test
    void testFinalVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("final String foo = 'bar';");
        VariableDeclaration varDecl = (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(varDecl.isIsFinal());
        Assertions.assertNotNull(varDecl.getVariables().get(0).getInitialValue());
    }

    @Test
    void testConstVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("const int x = 42;");
        VariableDeclaration varDecl = (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(varDecl.isIsConst());
    }

    @Test
    void testVarVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("var x = 10;");
        VariableDeclaration varDecl = (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(varDecl.isIsVar());
    }

    @Test
    void testMultipleVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("int x = 1, y = 2, z = 3;");
        VariableDeclaration varDecl = (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(3, varDecl.getVariables().size());
        Assertions.assertEquals("x", varDecl.getVariables().get(0).getName());
        Assertions.assertEquals("y", varDecl.getVariables().get(1).getName());
        Assertions.assertEquals("z", varDecl.getVariables().get(2).getName());
    }

    @Test
    void testNullableVariableDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary("String? nullable;");
        VariableDeclaration varDecl = (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(((TypeNotFunction) varDecl.getType()).isIsNullable());
    }

    // =========================================================================
    // 9. FUNCTIONS
    // =========================================================================

    @Test
    void testHelloWorldFunction() throws Exception {
        String code = "void main() { print('Hello World'); }";
        LibraryDeclaration lib = parseLibrary(code);

        DartFile result = parseHelper.parse(code);
        System.out.println(EmfFormatter.objToStr(result));
        
        TopLevelDeclaration firstDecl = lib.getDeclarations().get(0);
        Assertions.assertInstanceOf(FunctionDeclaration.class, firstDecl);
        FunctionDeclaration mainFunc = (FunctionDeclaration) firstDecl;
        Assertions.assertEquals("main", mainFunc.getName());

        // Con la nuova grammatica void è TypeNotFunction con isVoid=true
        if (mainFunc.getReturnType() != null) {
            Assertions.assertTrue(((TypeNotFunction) mainFunc.getReturnType()).isIsVoid(),
                "Return type dovrebbe essere void");
        }

        Block body = mainFunc.getBody().getBlock();
        Assertions.assertNotNull(body);
        Assertions.assertFalse(body.getStatements().isEmpty());

        NonLabelledStatement stmt = body.getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(ExpressionStatement.class, stmt);
        FunctionCall call = (FunctionCall) ((ExpressionStatement) stmt).getExpression();
        Assertions.assertInstanceOf(IdentifierRef.class, call.getReceiver());
        Assertions.assertEquals("print", ((IdentifierRef) call.getReceiver()).getName());

        ArgumentList argList = call.getArgs().getArgumentList();
        Assertions.assertInstanceOf(ArgumentListPositionalThenNamed.class, argList);

        ArgumentListPositionalThenNamed pos =
            (ArgumentListPositionalThenNamed) argList;

        Assertions.assertEquals(1, pos.getPositional().size());
        Assertions.assertInstanceOf(StringLiteral.class, pos.getPositional().get(0));
        Assertions.assertEquals("Hello World",
            ((StringLiteral) pos.getPositional().get(0)).getParts().get(0));
    }

    @Test
    void testFunctionVsVariableAmbiguity() throws Exception {
        String code =
            "String foo;\n" +
            "String bar() { return 'hello'; }\n";

        LibraryDeclaration lib = parseLibrary(code);
        Assertions.assertEquals(2, lib.getDeclarations().size());

        // Prima: variabile
        Assertions.assertInstanceOf(VariableDeclaration.class,
            lib.getDeclarations().get(0));
        VariableDeclaration varDecl =
            (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals("foo", varDecl.getVariables().get(0).getName());
        Assertions.assertEquals("String", ((TypeNotFunction) varDecl.getType()).getName().getName());

        // Seconda: funzione
        Assertions.assertInstanceOf(FunctionDeclaration.class,
            lib.getDeclarations().get(1));
        FunctionDeclaration funcDecl =
            (FunctionDeclaration) lib.getDeclarations().get(1);
        Assertions.assertEquals("bar", funcDecl.getName());
        Assertions.assertEquals("String",
            ((TypeNotFunction) funcDecl.getReturnType()).getName().getName());

        Block body = funcDecl.getBody().getBlock();
        Assertions.assertNotNull(body);
        NonLabelledStatement stmt =
            body.getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(ReturnStatement.class, stmt);
        ReturnStatement ret = (ReturnStatement) stmt;
        Assertions.assertInstanceOf(StringLiteral.class, ret.getExpression());
        Assertions.assertEquals("hello",
            ((StringLiteral) ret.getExpression()).getParts().get(0));
    }

    @Test
    void testFunctionWithNamedParameters() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void greet({required String name, int age = 0}) {}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals("greet", func.getName());
        NamedFormalParameters named = (NamedFormalParameters)
            func.getSignature().getParameters().getOptionalParameters();
        Assertions.assertNotNull(named);
        Assertions.assertEquals(2, named.getParameters().size());
        Assertions.assertTrue(
            named.getParameters().get(0).isIsRequired());
    }

    @Test
    void testFunctionWithOptionalPositionalParameters() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "int add(int a, [int b = 0]) { return a; }");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(
            func.getSignature().getParameters().getOptionalParameters());
        Assertions.assertInstanceOf(OptionalPositionalFormalParameters.class,
            func.getSignature().getParameters().getOptionalParameters());
    }

    @Test
    void testAsyncFunction() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "Future<String> fetchData() async { return 'data'; }");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(func.getBody().isIsAsync());
    }

    @Test
    void testArrowFunction() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "int double(int x) => x * 2;");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(func.getBody().getExpression());
        Assertions.assertNull(func.getBody().getBlock());
    }

    @Test
    void testExternalFunction() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "external void nativeFunc();");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(func.isIsExternal());
    }

    @Test
    void testFunctionWithFunctionTypeParameter() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void execute(void Function(int) callback) {}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(func);
        // Il parametro ha tipo FunctionType
        SimpleFormalParameter param = (SimpleFormalParameter)
            func.getSignature().getParameters()
                .getNormalParameters().get(0);
        Assertions.assertInstanceOf(FunctionType.class, param.getType());
    }

    // =========================================================================
    // 10. CLASSES
    // =========================================================================

    @Test
    void testEmptyClass() throws Exception {
        LibraryDeclaration lib = parseLibrary("class Foo {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals("Foo", cls.getName());
        Assertions.assertTrue(cls.getMembers().isEmpty());
    }

    @Test
    void testAbstractClass() throws Exception {
        LibraryDeclaration lib = parseLibrary("abstract class Animal {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(cls.isIsAbstract());
    }

    @Test
    void testClassWithSuperclass() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Dog extends Animal {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(cls.getSuperclass());
        Assertions.assertEquals("Animal",
            ((TypeNotFunction) cls.getSuperclass().getType()).getName().getName());
    }

    @Test
    void testClassWithInterfaces() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class MyClass implements Runnable, Closeable {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(cls.getInterfaces());
        Assertions.assertEquals(2,
            cls.getInterfaces().getTypes().size());
    }

    @Test
    void testClassWithMixins() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class MyClass extends Base with Mixin1, Mixin2 {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(cls.getSuperclass().getMixins());
        Assertions.assertEquals(2,
            cls.getSuperclass().getMixins().getTypes().size());
    }

    @Test
    void testConstructorDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Point {\n" +
            "  int x;\n" +
            "  int y;\n" +
            "  Point(this.x, this.y);\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(3, cls.getMembers().size());

        // Terzo membro: costruttore
        MemberDeclaration ctorMember = cls.getMembers().get(2);
        Assertions.assertNotNull(ctorMember.getConstructor());
        Assertions.assertEquals("Point",
            ctorMember.getConstructor().getName().getClassName());

        // Verifica this.x e this.y come FieldFormalParameter
        FormalParameterList params =
            ctorMember.getConstructor().getParameters();
        Assertions.assertEquals(2, params.getNormalParameters().size());
        Assertions.assertInstanceOf(FieldFormalParameter.class,
            params.getNormalParameters().get(0));
        Assertions.assertEquals("x",
            ((FieldFormalParameter) params.getNormalParameters()
                .get(0)).getName());
    }

    @Test
    void testConstructorWithInitializers() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Point {\n" +
            "  final int x;\n" +
            "  final int y;\n" +
            "  Point(int x, int y) : x = x, y = y;\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        MemberDeclaration ctorMember = cls.getMembers().get(2);
        Assertions.assertNotNull(ctorMember.getInitializers());
        Assertions.assertEquals(2,
            ctorMember.getInitializers().getEntries().size());
    }

    @Test
    void testNamedConstructor() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Point {\n" +
            "  int x; int y;\n" +
            "  Point.origin() : x = 0, y = 0 {}\n" +  // removed semicolon, added body
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        MemberDeclaration ctorMember = cls.getMembers().get(2);
        Assertions.assertNotNull(ctorMember.getConstructor());
        Assertions.assertEquals("origin",
            ctorMember.getConstructor().getName().getConstructorId());
    }

    @Test
    void testFactoryConstructor() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Singleton {\n" +
            "  factory Singleton() { return Singleton._internal(); }\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        MemberDeclaration member = cls.getMembers().get(0);
        Assertions.assertNotNull(member.getFactory());
    }

    @Test
    void testRedirectingFactoryConstructor() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class MyList {\n" +
            "  factory MyList.from(List src) = _MyList;\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        MemberDeclaration member = cls.getMembers().get(0);
        Assertions.assertNotNull(member.getRedirectingFactory());
    }

    @Test
    void testStaticMembers() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class MathUtils {\n" +
            "  static const double pi = 3.14;\n" +
            "  static int counter = 0;\n" +
            "  static void reset() {}\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(3, cls.getMembers().size());

        // static const pi
        MemberDeclaration piMember = cls.getMembers().get(0);
        Assertions.assertNotNull(piMember.getDeclaration());
        Assertions.assertTrue(piMember.getDeclaration().isIsStatic());
        Assertions.assertTrue(piMember.getDeclaration().isIsConst());

        // static void reset()
        MemberDeclaration resetMember = cls.getMembers().get(2);
        Assertions.assertNotNull(resetMember.getMethod());
        Assertions.assertTrue(resetMember.getMethod().isIsStatic());
    }

    @Test
    void testGetterAndSetter() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Circle {\n" +
            "  double _radius = 0;\n" +
            "  double get radius => _radius;\n" +
            "  set radius(double r) { _radius = r; }\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(3, cls.getMembers().size());

        MemberDeclaration getter = cls.getMembers().get(1);
        Assertions.assertTrue(getter.getMethod().isIsGetter());

        MemberDeclaration setter = cls.getMembers().get(2);
        Assertions.assertTrue(setter.getMethod().isIsSetter());
    }

    @Test
    void testOperatorOverload() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Vector {\n" +
            "  int x; int y;\n" +
            "  Vector operator +(Vector other) { return Vector(); }\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        MemberDeclaration opMember = cls.getMembers().get(2);
        Assertions.assertTrue(opMember.getMethod().isIsOperator());
        Assertions.assertEquals("+", opMember.getMethod().getOperator());
    }

    @Test
    void testGenericClass() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Box<T> {\n" +
            "  T value;\n" +
            "}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(cls.getTypeParameters());
        Assertions.assertEquals(1,
            cls.getTypeParameters().getParameters().size());
        Assertions.assertEquals("T",
            cls.getTypeParameters().getParameters().get(0).getName());
    }

    // =========================================================================
    // 12. MIXINS
    // =========================================================================

    @Test
    void testMixinDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "mixin Flyable {\n" +
            "  void fly() {}\n" +
            "}");
        MixinDeclaration mixin =
            (MixinDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals("Flyable", mixin.getName());
        Assertions.assertEquals(1, mixin.getMembers().size());
    }

    @Test
    void testMixinWithOnClause() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "mixin Flyable on Animal {\n" +
            "  void fly() {}\n" +
            "}");
        MixinDeclaration mixin =
            (MixinDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(1, mixin.getOnTypes().size());
        Assertions.assertEquals("Animal",
            ((TypeNotFunction) mixin.getOnTypes().get(0)).getName().getName());
    }

    @Test
    void testMixinApplicationClass() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class FlyingDog = Dog with Flyable;");
        MixinApplicationClass mac =
            (MixinApplicationClass) lib.getDeclarations().get(0);
        Assertions.assertEquals("FlyingDog", mac.getName());
        Assertions.assertEquals("Dog", ((TypeNotFunction) mac.getType()).getName().getName());
    }

    // =========================================================================
    // 13. EXTENSIONS
    // =========================================================================

    @Test
    void testExtensionDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "extension StringExt on String {\n" +
            "  String shout() => toUpperCase();\n" +
            "}");
        ExtensionDeclaration ext =
            (ExtensionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals("StringExt", ext.getName());
        Assertions.assertEquals("String",
            ((TypeNotFunction) ext.getOnType()).getName().getName());
        Assertions.assertEquals(1, ext.getMembers().size());
    }

    @Test
    void testAnonymousExtension() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "extension on int {\n" +
            "  bool get isEven => this % 2 == 0;\n" +
            "}");
        ExtensionDeclaration ext =
            (ExtensionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNull(ext.getName());
    }

    // =========================================================================
    // 14. ENUMS
    // =========================================================================

    @Test
    void testSimpleEnum() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "enum Color { red, green, blue }");
        EnumDeclaration enm =
            (EnumDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals("Color", enm.getName());
        Assertions.assertEquals(3, enm.getEntries().size());
        Assertions.assertEquals("red",
            enm.getEntries().get(0).getName());
    }

    @Test
    void testEnhancedEnum() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "enum Color {\n" +
            "  red, green, blue;\n" +
            "  String get label => name;\n" +
            "}");
        EnumDeclaration enm =
            (EnumDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(3, enm.getEntries().size());
        Assertions.assertEquals(1, enm.getMembers().size());
    }

    @Test
    void testEnumWithTrailingComma() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "enum Direction { north, south, east, west, }");
        EnumDeclaration enm =
            (EnumDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(4, enm.getEntries().size());
    }

    // =========================================================================
    // 15. GENERICS
    // =========================================================================

    @Test
    void testGenericFunction() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "T identity<T>(T value) => value;");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(
            func.getSignature().getTypeParameters());
        Assertions.assertEquals("T",
            func.getSignature().getTypeParameters()
                .getParameters().get(0).getName());
    }

    @Test
    void testBoundedTypeParameter() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Sorter<T extends Comparable<T>> {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        TypeParameter tp =
            cls.getTypeParameters().getParameters().get(0);
        Assertions.assertEquals("T", tp.getName());
        Assertions.assertNotNull(tp.getBound());
    }

    // =========================================================================
    // 17. EXPRESSIONS
    // =========================================================================

    @Test
    void testBinaryExpressions() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var a = 1 + 2;\n" +
            "  var b = 3 * 4;\n" +
            "  var c = true && false;\n" +
            "  var d = 1 > 2;\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testNullAwareOperators() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  String? x;\n" +
            "  var len = x?.length;\n" +
            "  var val = x ?? 'default';\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testCascadeExpression() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var sb = StringBuffer()\n" +
            "    ..write('hello')\n" +
            "    ..write(' world');\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testThrowExpression() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void check(int x) {\n" +
            "  if (x < 0) throw 'negative';\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testTypeCheckExpressions() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  Object o = 'hello';\n" +
            "  var isStr = o is String;\n" +
            "  var asStr = o as String;\n" +
            "  var notStr = o is! int;\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testListLiteral() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var list = [1, 2, 3];\n" +
            "  var typed = <String>['a', 'b'];\n" +
            "  var constList = const [1, 2];\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testMapLiteral() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var map = {'key': 'value', 'a': 'b'};\n" +
            "  var typed = <String, int>{'x': 1};\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testConditionalExpression() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var x = true ? 1 : 2;\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testNewAndConstExpressions() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var p = new Point(1, 2);\n" +
            "  var c = const Color(0xFF);\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testIndexExpression() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var list = [1, 2, 3];\n" +
            "  var x = list[0];\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testNullAssertExpression() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  String? x = 'hello';\n" +
            "  var len = x!.length;\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    // =========================================================================
    // 18. STATEMENTS
    // =========================================================================

    @Test
    void testIfElseStatement() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  if (true) { } else { }\n" +
            "}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(IfStatement.class, stmt);
    }

    @Test
    void testForLoop() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  for (int i = 0; i < 10; i++) {}\n" +
            "}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(ForStatement.class, stmt);
    }

    @Test
    void testForInLoop() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  for (var x in [1,2,3]) {}\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testWhileLoop() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  while (true) { break; }\n" +
            "}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(WhileStatement.class, stmt);
    }

    @Test
    void testDoWhileLoop() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  do { } while (false);\n" +
            "}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(DoStatement.class, stmt);
    }

    @Test
    void testSwitchStatement() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  switch (1) {\n" +
            "    case 1: break;\n" +
            "    default: break;\n" +
            "  }\n" +
            "}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(SwitchStatement.class, stmt);
        SwitchStatement sw = (SwitchStatement) stmt;
        Assertions.assertEquals(1, sw.getCases().size());
        Assertions.assertNotNull(sw.getDefaultCase());
    }

    @Test
    void testTryCatchFinally() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  try {\n" +
            "  } on Exception catch (e) {\n" +
            "  } finally {\n" +
            "  }\n" +
            "}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(TryStatement.class, stmt);
        TryStatement tr = (TryStatement) stmt;
        Assertions.assertEquals(1, tr.getCatchClauses().size());
        Assertions.assertNotNull(tr.getFinallyBlock());
    }

    @Test
    void testReturnStatement() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "int foo() { return 42; }");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        NonLabelledStatement stmt =
            func.getBody().getBlock().getStatements().get(0).getStatement();
        Assertions.assertInstanceOf(ReturnStatement.class, stmt);
        ReturnStatement ret = (ReturnStatement) stmt;
        Assertions.assertInstanceOf(NumberLiteral.class, ret.getExpression());
        Assertions.assertEquals(42,
            ((NumberLiteral) ret.getExpression()).getIntValue());
    }

    @Test
    void testAssertStatement() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  assert(true);\n" +
            "  assert(1 > 0, 'must be positive');\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testYieldStatement() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "Iterable<int> gen() sync* {\n" +
            "  yield 1;\n" +
            "  yield* [2, 3];\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testLabeledStatement() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  outer: for (var i = 0; i < 3; i++) {\n" +
            "    for (var j = 0; j < 3; j++) {\n" +
            "      if (j == 1) break outer;\n" +
            "    }\n" +
            "  }\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testLocalFunctionDeclaration() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  int square(int x) => x * x;\n" +
            "  print(square(4));\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    // =========================================================================
    // 19. LIBRARIES
    // =========================================================================

    @Test
    void testLibraryWithImports() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "import 'dart:core';\n" +
            "import 'dart:async' as async;\n" +
            "void main() {}");
        Assertions.assertEquals(2, lib.getDirectives().size());
        Assertions.assertInstanceOf(LibraryImport.class,
            lib.getDirectives().get(0));
        LibraryImport imp = (LibraryImport) lib.getDirectives().get(1);
        Assertions.assertEquals("async", imp.getPrefix());
    }

    @Test
    void testLibraryWithShowHide() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "import 'dart:math' show Random, pi;\n" +
            "import 'dart:io' hide File;\n" +
            "void main() {}");
        LibraryImport show = (LibraryImport) lib.getDirectives().get(0);
        Assertions.assertEquals(1, show.getCombinators().size());
        Assertions.assertEquals(2,
            show.getCombinators().get(0).getIdentifiers().size());
    }

    @Test
    void testLibraryWithExport() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "export 'src/models.dart';\n" +
            "export 'src/utils.dart' show Helper;");
        Assertions.assertEquals(2, lib.getDirectives().size());
        Assertions.assertInstanceOf(LibraryExport.class,
            lib.getDirectives().get(1));
    }

    @Test
    void testLibraryName() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "library my.dart.library;\n" +
            "void main() {}");
        Assertions.assertNotNull(lib.getLibraryName());
        Assertions.assertEquals("my.dart.library",
            lib.getLibraryName().getName());
    }

    // =========================================================================
    // 20. TYPES
    // =========================================================================

    @Test
    void testFunctionType() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void Function(int x) myFunc;\n" +
            "int Function(String, bool) callback;");
        Assertions.assertEquals(2, lib.getDeclarations().size());
        VariableDeclaration v1 =
            (VariableDeclaration) lib.getDeclarations().get(0);
        Assertions.assertInstanceOf(FunctionType.class, v1.getType());
    }

    @Test
    void testNullableFunctionType() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void Function(int)? maybeCallback;");
        VariableDeclaration var =
            (VariableDeclaration) lib.getDeclarations().get(0);
        FunctionType ft = (FunctionType) var.getType();
        Assertions.assertTrue(
            ft.getTails().get(0).isIsNullable());
    }

    @Test
    void testTypeAlias() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "typedef IntCallback = void Function(int);\n" +
            "typedef Predicate<T> = bool Function(T);");
        Assertions.assertEquals(2, lib.getDeclarations().size());
        TypeAlias ta = (TypeAlias) lib.getDeclarations().get(0);
        Assertions.assertEquals("IntCallback", ta.getName());
    }

    @Test
    void testOldStyleTypeAlias() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "typedef void Callback(int x);");
        TypeAlias ta = (TypeAlias) lib.getDeclarations().get(0);
        Assertions.assertEquals("Callback", ta.getName());
        Assertions.assertNotNull(ta.getSignature());
    }

    @Test
    void testGenericTypeArguments() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "Map<String, List<int>> data;");
        VariableDeclaration var =
            (VariableDeclaration) lib.getDeclarations().get(0);
        TypeArguments args = ((TypeNotFunction) var.getType()).getTypeArguments();
        Assertions.assertNotNull(args);
        Assertions.assertEquals(2, args.getTypes().size());
        // Il secondo argomento è List<int>
        TypeNotFunction listType = (TypeNotFunction) args.getTypes().get(1);
        Assertions.assertEquals("List", listType.getName().getName());
        Assertions.assertNotNull(listType.getTypeArguments());
    }

    // =========================================================================
    // METADATA
    // =========================================================================

    @Test
    void testMetadata() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "@override\n" +
            "@deprecated\n" +
            "void oldMethod() {}");
        FunctionDeclaration func =
            (FunctionDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(2, func.getMetadata().size());
        Assertions.assertEquals("override",
            func.getMetadata().get(0).getName());
    }

    @Test
    void testMetadataWithArguments() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "@Author('Alice', year: 2024)\n" +
            "class MyClass {}");
        ClassDeclaration cls =
            (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertEquals(1, cls.getMetadata().size());
        Assertions.assertNotNull(
            cls.getMetadata().get(0).getArguments());
    }

    // =========================================================================
    // SPEC COMPLETENESS TESTS
    // =========================================================================

    private PartDeclaration parsePart(String code) throws Exception {
        DartFile result = parseHelper.parse(code);
        Assertions.assertNotNull(result);
        Assertions.assertTrue(result.eResource().getErrors().isEmpty(),
            "Parser errors: " + result.eResource().getErrors());
        Assertions.assertInstanceOf(PartDeclaration.class, result);
        return (PartDeclaration) result;
    }

    private void assertParseError(String code) throws Exception {
        DartFile result = parseHelper.parse(code);
        Assertions.assertNotNull(result);
        Assertions.assertFalse(result.eResource().getErrors().isEmpty(),
            "Expected parser error for: " + code);
    }

    @Test
    void testOptionalOnlyAndTrailingCommaParameters() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void posOnly([int a = 1, int? b,]) {}\n" +
            "void namedOnly({@deprecated required String name, int age: 0,}) {}\n" +
            "void normalTrailing(int a, int b,) {}\n" +
            "void Function([int])? optFnType;\n" +
            "void Function({required int x,})? namedFnType;");
        Assertions.assertEquals(5, lib.getDeclarations().size());
    }

    @Test
    void testFieldFormalParametersWithModifiersAndFunctionSignature() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Point {\n" +
            "  final int x;\n" +
            "  final void Function(int)? cb;\n" +
            "  const Point(final int this.x, [void this.cb(int a)?]);\n" +
            "}");
        Assertions.assertEquals(1, lib.getDeclarations().size());
    }

    @Test
    void testClassWithMixinsOnlyAndAbstractAndExternalMembers() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "abstract class Service with Loggable, Serializable {\n" +
            "  external Service();\n" +
            "  external const Service.fixed();\n" +
            "  external factory Service.create();\n" +
            "  covariant late final int a, b;\n" +
            "  int get count;\n" +
            "  set count(int value);\n" +
            "  void run();\n" +
            "  T transform<T>(T Function(int) fn);\n" +
            "  Service operator +(Service other);\n" +
            "  external static void nativeHook();\n" +
            "}");
        ClassDeclaration cls = (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertNotNull(cls.getSuperclass());
        Assertions.assertNotNull(cls.getSuperclass().getMixins());
        Assertions.assertNull(cls.getSuperclass().getType());
        Assertions.assertEquals(10, cls.getMembers().size());
    }

    @Test
    void testConstAndRedirectingGenerativeConstructors() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Vector {\n" +
            "  final int x, y;\n" +
            "  const Vector(this.x, this.y);\n" +
            "  const Vector.zero() : this(0, 0);\n" +
            "  Vector.unitX() : this(1, 0);\n" +
            "  factory Vector.from(Vector other) = p.VectorImpl<int>.copy;\n" +
            "}");
        Assertions.assertEquals(1, lib.getDeclarations().size());
    }

    @Test
    void testGenericMethodsAndNestedGenerics() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Repo {\n" +
            "  Map<String, List<Set<int>>> cache = {};\n" +
            "  T find<T extends Comparable<List<T>>>(String key) => throw 'unimpl';\n" +
            "}\n" +
            "void main() {\n" +
            "  var x = 16 >> 2;\n" +
            "  var y = 16 >>> 1;\n" +
            "  x >>= 1;\n" +
            "  y >>>= 1;\n" +
            "}");
        Assertions.assertEquals(2, lib.getDeclarations().size());
    }

    @Test
    void testNumericAndStringLiterals() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var a = 3.14;\n" +
            "  var b = .5;\n" +
            "  var c = 1e5;\n" +
            "  var d = 1.25e-3;\n" +
            "  var e = 0xDEADBEEF;\n" +
            "  var f = 1.toString();\n" +
            "  var g = 1..abs();\n" +
            "  var s1 = 'single' \"double\";\n" +
            "  var s2 = '''multi\\nline 'quote' ''two'' ''';\n" +
            "  var s3 = \"\"\"double multi\\nline\"\"\";\n" +
            "  var s4 = r'raw \\n $notInterp';\n" +
            "  var s5 = r'''raw multi\\nline''';\n" +
            "  var s6 = 'interp $a and ${a + b}';\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testConstructorInvocationAndFunctionExpressions() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var list = List<int>.filled(3, 0);\n" +
            "  var map = p.Map<String, List<int>>.from({});\n" +
            "  var mapped = list.map((x) => x + 1);\n" +
            "  var genFn = <T>(T v) => v;\n" +
            "  var asyncFn = () async => 42;\n" +
            "  var idRes = genFn<int>(10);\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testComplexCascadesAndCollectionElements() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "void main() {\n" +
            "  var sb = StringBuffer()\n" +
            "    ?..write('a')\n" +
            "    ..prop.sub = 1\n" +
            "    ..[0] = 2\n" +
            "    ..fn<int>(3)\n" +
            "    ..val!;\n" +
            "  var assigned = sb = StringBuffer()..write('b');\n" +
            "  var xs = [1, ...[2], ...?null, if (true) 3 else 4, for (final i in [5, 6]) i,];\n" +
            "  var mp = {if (true) 'k': 1, for (var k in ['a', 'b']) k: 2,};\n" +
            "}");
        Assertions.assertNotNull(lib);
    }

    @Test
    void testSuperExpressions() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Child extends Parent {\n" +
            "  void test(dynamic other) {\n" +
            "    var a = -super;\n" +
            "    var b = ~super;\n" +
            "    var c = super + 1;\n" +
            "    var d = super * 2;\n" +
            "    var e = super == other;\n" +
            "    var f = super < other;\n" +
            "    var g = super & 1;\n" +
            "    var h = super >> 1;\n" +
            "    super.value++;\n" +
            "    super[0] = 42;\n" +
            "    var r = super(1, 2);\n" +
            "  }\n" +
            "}");
        Assertions.assertEquals(1, lib.getDeclarations().size());
    }

    @Test
    void testLocalDeclarationsStatementsAndTryCatch() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "Stream<int> gen(Stream<int> input) async* {\n" +
            "  String? nullableStr;\n" +
            "  List<int> items = [];\n" +
            "  void Function(int) cb = (x) {};\n" +
            "  @deprecated T localId<T>(T x) => x;\n" +
            "  ;\n" +
            "  for (int i = 0, j = 10; i < j; i++, j--) {}\n" +
            "  await for (final item in input) {\n" +
            "    yield item;\n" +
            "  }\n" +
            "  try {} finally {}\n" +
            "  try {} on FormatException {}\n" +
            "  try {} catch (e, st) {}\n" +
            "}");
        Assertions.assertEquals(1, lib.getDeclarations().size());
    }

    @Test
    void testScriptTagConfigurableUriPartsSymbolsAndContextualIdentifiers() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "#!/usr/bin/env dart\n" +
            "library my.app;\n" +
            "import 'a.dart' if (dart.library.io == 'true') 'b.dart' deferred as io show File hide Link;\n" +
            "part 'sub_part.dart';\n" +
            "void main() {\n" +
            "  var async = 1;\n" +
            "  var type = 2;\n" +
            "  var interface = 3;\n" +
            "  var $dollar = 4;\n" +
            "  var sym1 = #single;\n" +
            "  var sym2 = #a.b.c.d;\n" +
            "  var sym3 = #>>;\n" +
            "  var sym4 = #void;\n" +
            "}");
        Assertions.assertNotNull(lib.getScriptTag());
        PartDeclaration part1 = parsePart("part of my.app;\nint helper() => 1;");
        Assertions.assertEquals("my.app", part1.getPartHeader().getName());
        PartDeclaration part2 = parsePart("part of 'main.dart';\nvoid helper2() {}");
        Assertions.assertNotNull(part2.getPartHeader().getUri());
    }

    @Test
    void testSpecNegativeConstraints() throws Exception {
        // Extension cannot be named 'type' (Spec §13 / §17.38)
        assertParseError("extension type on int {}");
        // Built-in identifier cannot name a class (Spec §17.38)
        assertParseError("class interface {}");
        // Bare super is invalid as a standalone expression (Spec §17)
        assertParseError("void main() { var x = super; }");
        // try without on/catch or finally is invalid (Spec §18.11)
        assertParseError("void main() { try {} }");
        // void? is invalid (Spec §20.1)
        assertParseError("void? x;");
        // Null-aware cascade '?..' can only appear as the first cascade section (Spec §17.21.2)
        assertParseError("void main() { var a = b?..x?..y; }");
    }

    // =========================================================================
    // DART 3.0 EXTENSIONS (BEYOND DOWNLOADED PDF SPEC, PER DART.G)
    // =========================================================================

    @Test
    void testDart3ClassAndMixinModifiers() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "sealed class Result<T> { const Result(); }\n" +
            "final class Success<T> extends Result<T> {}\n" +
            "base class BaseService {}\n" +
            "interface class ApiContract {}\n" +
            "mixin class Loggable {}\n" +
            "abstract base class AbstractBase {}\n" +
            "abstract interface class AbstractInterface {}\n" +
            "abstract final class AbstractFinal {}\n" +
            "abstract mixin class AbstractMixin {}\n" +
            "base mixin class BaseMixinClass {}\n" +
            "abstract base mixin class AbstractBaseMixin {}\n" +
            "base mixin BaseMixin on BaseService {}\n" +
            "final class Applied = BaseService with Loggable;");
        Assertions.assertEquals(13, lib.getDeclarations().size());

        ClassDeclaration sealedCls = (ClassDeclaration) lib.getDeclarations().get(0);
        Assertions.assertTrue(sealedCls.isIsSealed());
        ClassDeclaration finalCls = (ClassDeclaration) lib.getDeclarations().get(1);
        Assertions.assertTrue(finalCls.isIsFinal());
        ClassDeclaration baseMixinCls = (ClassDeclaration) lib.getDeclarations().get(9);
        Assertions.assertTrue(baseMixinCls.isIsBase());
        Assertions.assertTrue(baseMixinCls.isIsMixin());
        MixinDeclaration baseMixin = (MixinDeclaration) lib.getDeclarations().get(11);
        Assertions.assertTrue(baseMixin.isIsBase());
        MixinApplicationClass applied = (MixinApplicationClass) lib.getDeclarations().get(12);
        Assertions.assertTrue(applied.isIsFinal());

        // Contextual keywords 'base', 'sealed', and 'when' remain valid identifiers
        parseLibrary(
            "class sealed {}\n" +
            "class base {}\n" +
            "class when {}\n" +
            "void main() { var base = 1; var sealed = 2; var when = 3; }");

        // Invalid modifier combinations are rejected
        assertParseError("sealed final class Invalid {}");
        assertParseError("interface mixin class Invalid2 {}");
    }

    @Test
    void testDart3Records() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "() emptyRec;\n" +
            "(int,) singlePos;\n" +
            "(int, String) pair;\n" +
            "(int id, {String name, bool active}) mixed;\n" +
            "({int x, int y})? nullableNamed;\n" +
            "(String, int) Function(bool) fnWithRecord;\n" +
            "(int, String) makePair(int a, String b) => (a, b);\n" +
            "void main() {\n" +
            "  var r0 = ();\n" +
            "  var r1 = (42,);\n" +
            "  var r2 = (1, 'two');\n" +
            "  var r3 = (name: 'dart', version: 3,);\n" +
            "  var r4 = const (10, flag: true);\n" +
            "  var g1 = (1 + 2);\n" +
            "  var f1 = r2.$1;\n" +
            "}");
        Assertions.assertEquals(8, lib.getDeclarations().size());
        Assertions.assertInstanceOf(RecordType.class, ((VariableDeclaration) lib.getDeclarations().get(0)).getType());
        RecordType nullable = (RecordType) ((VariableDeclaration) lib.getDeclarations().get(4)).getType();
        Assertions.assertTrue(nullable.isIsNullable());

        // Single positional record type without trailing comma is invalid
        assertParseError("(int) invalidSingleRecordType;");
        // Single parenthesized const expression without comma/label is not a record literal
        assertParseError("void main() { var bad = const (1); }");
    }

    @Test
    void testDart3PatternsAndSwitchExpressions() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "class Point { final int x; final int y; const Point(this.x, this.y); }\n" +
            "String classify(Object? obj, (int, String) pair, List<int> list, Map<String, int> map) {\n" +
            "  final (a, b) = pair;\n" +
            "  var [first, ..., last] = list;\n" +
            "  final {'k': val} = map;\n" +
            "  final Point(:x, y: final yVal) = Point(1, 2);\n" +
            "  (a, b) = (b.length, '$a');\n" +
            "  if (obj case int n when n > 0) {\n" +
            "    return 'pos $n';\n" +
            "  }\n" +
            "  for (final (i, s) in [pair]) {\n" +
            "    print('$i $s');\n" +
            "  }\n" +
            "  var coll = [if (obj case String s) s, for (final (i, _) in [pair]) i];\n" +
            "  switch (obj) {\n" +
            "    case >= 0 && < 10:\n" +
            "    case == null || != 0:\n" +
            "      break;\n" +
            "    case [var h, ...var rest] when h > 0:\n" +
            "      break;\n" +
            "    case const Point(0, 0):\n" +
            "    case const <int>[1, 2]:\n" +
            "    case const (1 + 2):\n" +
            "      break;\n" +
            "    case (var p as int)!:\n" +
            "      break;\n" +
            "    case var _?:\n" +
            "      break;\n" +
            "  }\n" +
            "  return switch (obj) {\n" +
            "    Point(x: > 0 && final px, :y) when px > y => 'p',\n" +
            "    (int v, String s) => '$v:$s',\n" +
            "    {'a': var av} => '$av',\n" +
            "    _ => 'other',\n" +
            "  };\n" +
            "}");
        Assertions.assertEquals(2, lib.getDeclarations().size());
    }

    @Test
    void testDart3FullSampleProgram() throws Exception {
        LibraryDeclaration lib = parseLibrary(
            "library dart_ide_test;\n" +
            "import 'dart:async';\n" +
            "import 'dart:math' as math;\n" +
            "enum TaskStatus { pending, running, completed, failed }\n" +
            "sealed class Result<T> {\n" +
            "  const Result();\n" +
            "}\n" +
            "final class Success<T> extends Result<T> {\n" +
            "  final T value;\n" +
            "  const Success(this.value);\n" +
            "}\n" +
            "final class Failure<T> extends Result<T> {\n" +
            "  final String message;\n" +
            "  const Failure(this.message);\n" +
            "}\n" +
            "mixin Timestamped {\n" +
            "  DateTime get createdAt => DateTime.now();\n" +
            "}\n" +
            "class Task with Timestamped {\n" +
            "  final String id;\n" +
            "  final String title;\n" +
            "  TaskStatus status;\n" +
            "  Task(this.id, this.title, {this.status = TaskStatus.pending});\n" +
            "  (String, TaskStatus) summary() => (title, status);\n" +
            "  @override\n" +
            "  String toString() => 'Task($id: $title [$status])';\n" +
            "}\n" +
            "Future<Result<double>> computeCircleArea(double radius) async {\n" +
            "  await Future<void>.delayed(const Duration(milliseconds: 50));\n" +
            "  if (radius < 0) {\n" +
            "    return const Failure('Radius must be non-negative');\n" +
            "  }\n" +
            "  return Success(math.pi * radius * radius);\n" +
            "}\n" +
            "String formatResult(Result<double> result) => switch (result) {\n" +
            "  Success(value: final area) when area > 10 => 'Large area: ${area.toStringAsFixed(2)}',\n" +
            "  Success(value: final area) => 'Small area: ${area.toStringAsFixed(2)}',\n" +
            "  Failure(message: final msg) => 'Error: $msg',\n" +
            "};\n" +
            "Future<void> main() async {\n" +
            "  final tasks = <Task>[\n" +
            "    Task('1', 'Parse grammar', status: TaskStatus.completed),\n" +
            "    Task('2', 'Test outline'),\n" +
            "  ];\n" +
            "  for (final task in tasks) {\n" +
            "    final (title, status) = task.summary();\n" +
            "    print('$title -> ${status.name} (${task.createdAt.year})');\n" +
            "  }\n" +
            "  final res = await computeCircleArea(5);\n" +
            "  print(formatResult(res));\n" +
            "}");
        Assertions.assertEquals(9, lib.getDeclarations().size());
    }

    @Test
    void testFunctionHeaderDisambiguationReportsBodyErrorLocally() throws Exception {
        DartFile result = parseHelper.parse("void main() {\n  var x = 1\n}");
        Assertions.assertNotNull(result);
        Assertions.assertFalse(result.eResource().getErrors().isEmpty());
        LibraryDeclaration lib = (LibraryDeclaration) result;
        String errorsText = result.eResource().getErrors().toString();
        Assertions.assertEquals(1, lib.getDeclarations().size(), "Expected single FunctionDeclaration, got errors: " + errorsText);
        Assertions.assertInstanceOf(FunctionDeclaration.class, lib.getDeclarations().get(0));
        Assertions.assertEquals("main", ((FunctionDeclaration) lib.getDeclarations().get(0)).getName());
        Assertions.assertFalse(errorsText.contains("mismatched input '('"),
            "Should not backtrack to VariableDeclaration on '(', got: " + errorsText);
        Assertions.assertTrue(
            result.eResource().getErrors().stream()
                .allMatch(err -> err instanceof org.eclipse.xtext.diagnostics.Diagnostic
                    && ((org.eclipse.xtext.diagnostics.Diagnostic) err).getLine() > 1),
            "All syntax errors should be reported inside body (line > 1), got: " + errorsText);
    }
}