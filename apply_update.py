import pathlib
p = pathlib.Path('src/gametest/java/dev/nodevin/tweaks/test/SmokeTest.java')
s = p.read_text(encoding='utf-8')
a = s.index('            Object[] pages = context.computeOnClient')
b = s.index('            for (Object page : pages) {')
s = s[:a] + '''            Object[] pages = pages();
''' + s[b:]
s = s.replace('    private static void set(Object target, String name, Object value) throws ReflectiveOperationException {\n        Field f = MainScreen.class.getDeclaredField(name);\n        f.setAccessible(true);\n        f.set(target, value);\n    }', '''    private static Field field(String name) {
        try {
            Field f = MainScreen.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static Object[] pages() {
        return field("page").getType().getEnumConstants();
    }

    private static void set(Object target, String name, Object value) {
        try {
            field(name).set(target, value);
        } catch (IllegalAccessException e) {
            throw new AssertionError(e);
        }
    }''')
p.write_text(s, encoding='utf-8')
