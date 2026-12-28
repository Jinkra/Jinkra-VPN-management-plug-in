package me.egg82.antivpn.compat;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/** 替代已下线的 ninja.egg82:reflection-utils，扫描插件 jar 内的类和资源。 */
public final class PackageFilter {
    private PackageFilter() { }

    @SuppressWarnings("unchecked")
    public static <T> List<Class<T>> getClasses(Class<T> clazz, String packageName, boolean recursive, boolean keepInterfaces, boolean keepAbstracts) {
        List<Class<T>> retVal = new ArrayList<>();
        String prefix = packageName.replace('.', '/') + "/";
        for (String entry : getResources(prefix)) {
            String rest = entry.substring(prefix.length());
            if (!entry.endsWith(".class") || (!recursive && rest.indexOf('/') >= 0)) {
                continue;
            }
            Class<?> c;
            try {
                c = Class.forName(entry.substring(0, entry.length() - 6).replace('/', '.'), false, PackageFilter.class.getClassLoader());
            } catch (ClassNotFoundException | NoClassDefFoundError ex) {
                continue;
            }
            if (clazz.isAssignableFrom(c)
                    && (keepInterfaces || !c.isInterface())
                    && (keepAbstracts || c.isInterface() || !Modifier.isAbstract(c.getModifiers()))) {
                retVal.add((Class<T>) c);
            }
        }
        return retVal;
    }

    /** 列出插件 jar 内以 prefix 开头的全部文件。 */
    public static List<String> getResources(String prefix) {
        List<String> retVal = new ArrayList<>();
        try (JarFile jar = new JarFile(new File(PackageFilter.class.getProtectionDomain().getCodeSource().getLocation().toURI()))) {
            for (Enumeration<JarEntry> e = jar.entries(); e.hasMoreElements(); ) {
                JarEntry entry = e.nextElement();
                if (!entry.isDirectory() && entry.getName().startsWith(prefix)) {
                    retVal.add(entry.getName());
                }
            }
        } catch (IOException | URISyntaxException ex) {
            throw new IllegalStateException("Could not read plugin jar.", ex);
        }
        return retVal;
    }
}
