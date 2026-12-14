# Как интегрировать Voxy NeoForge jar

## Быстрый старт

### 1. Поместите jar-файл в libs/

```bash
mkdir -p libs
cp /путь/к/neo-voxy-0.4.11.jar libs/
```

### 2. Отредактируйте build.gradle

Найдите блок `dependencies` и замените его:

```gradle
dependencies {
    // Voxy NeoForge build
    compileOnly files('libs/neo-voxy-0.4.11.jar')
}
```

### 3. Обновите ShaderLoaderMixin.java

Замените первые строки файла:

**Было:**
```java
package com.amdfix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Patches the HIZ (occlusion) depth sampling in Voxy's shaders to work around
 * broken behavior of {@code texelFetch} on AMD Radeon RX 500 series drivers.
 *
 * <p>Target class: {@code me.cortex.voxy.client.core.gl.shader.ShaderLoader},
 * method: {@code public static String parse(String id)}.</p>
 *
 * <p>The target is declared as a string so this mod compiles without requiring
 * Voxy on the classpath at build time. If you have the Voxy NeoForge jar in
 * libs/, you can optionally change the annotation to use the direct class
 * reference: {@code @Mixin(ShaderLoader.class)} with appropriate import.</p>
 */
@Mixin(value = "me.cortex.voxy.client.core.gl.shader.ShaderLoader")
public class ShaderLoaderMixin {

    @Inject(method = "parse(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
```

**Стало:**
```java
package com.amdfix.mixin;

import me.cortex.voxy.client.core.gl.shader.ShaderLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Patches the HIZ (occlusion) depth sampling in Voxy's shaders to work around
 * broken behavior of {@code texelFetch} on AMD Radeon RX 500 series drivers.
 *
 * <p>Targets the {@link ShaderLoader#parse(String)} method and modifies the
 * returned GLSL source to add a safety check for invalid depth values.</p>
 */
@Mixin(ShaderLoader.class)
public class ShaderLoaderMixin {

    @Inject(method = "parse", at = @At("RETURN"), cancellable = true)
```

### 4. Пересоберите проект

```bash
./gradlew clean build
```

## Проверка успешной интеграции

После сборки проверьте:
- Компиляция прошла без ошибок
- В логах нет предупреждений о ненайденном классе `ShaderLoader`
- Мод работает с установленным Voxy

## Откат изменений

Если возникли проблемы, просто удалите зависимость из `build.gradle` и верните string-based аннотацию в `ShaderLoaderMixin.java`.
