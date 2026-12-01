# Интеграция Voxy NeoForge Build

## Текущее состояние

Мод **AMD Patch for Voxy** для NeoForge использует **string-based** ссылку на класс `ShaderLoader` из Voxy. Это позволяет собирать проект без обязательной зависимости от Voxy jar-файла.

## Опциональная интеграция локального Voxy build

Если вы хотите использовать Voxy как compile-time зависимость (для проверки типов и автодополнения в IDE), выполните следующие шаги:

### Шаг 1: Поместите jar-файл в libs/

```bash
# Создайте директорию libs, если её нет
mkdir -p libs

# Скопируйте ваш Voxy NeoForge jar в эту директорию
cp /path/to/neo-voxy-0.4.11.jar libs/
```

### Шаг 2: Раскомментируйте зависимость в build.gradle

Откройте `build.gradle` и замените блок `dependencies`:

**Было:**
```gradle
dependencies {
    // NOTE: To use the local Voxy NeoForge build, place neo-voxy-0.4.11.jar in libs/ 
    // and uncomment the following line:
    // compileOnly files('libs/neo-voxy-0.4.11.jar')
    //
    // The mixin currently uses string-based target reference to avoid compile-time dependency.
}
```

**Стало:**
```gradle
dependencies {
    // Voxy NeoForge build — local jar from libs/ directory
    compileOnly files('libs/neo-voxy-0.4.11.jar')
}
```

### Шаг 3: Обновите ShaderLoaderMixin.java

Откройте `src/main/java/com/amdfix/mixin/ShaderLoaderMixin.java` и измените аннотацию:

**Было:**
```java
@Mixin(value = "me.cortex.voxy.client.core.gl.shader.ShaderLoader")
public class ShaderLoaderMixin {

    @Inject(method = "parse(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true)
```

**Стало:**
```java
import me.cortex.voxy.client.core.gl.shader.ShaderLoader;

@Mixin(ShaderLoader.class)
public class ShaderLoaderMixin {

    @Inject(method = "parse", at = @At("RETURN"), cancellable = true)
```

### Шаг 4: Пересоберите проект

```bash
./gradlew clean build
```

## Преимущества каждого подхода

### String-based (текущий подход):
✅ Не требует наличия Voxy jar при сборке  
✅ Мод работает даже если Voxy не установлен (mixin просто не применится)  
✅ Меньше зависимостей  

### Direct class reference (опциональный подход):
✅ Проверка типов на этапе компиляции  
✅ Автодополнение в IDE  
✅ Раннее обнаружение ошибок при изменении API Voxy  

## Рекомендация

Для production-сборки оставьте **string-based** подход — он более устойчив к изменениям и не требует дополнительных зависимостей. Используйте **direct class reference** только при активной разработке и тестировании с конкретной версией Voxy.

## Проверка работы

После сборки проверьте, что mixin применяется корректно:

1. Установите Voxy NeoForge build в папку `mods` вашего Minecraft сервера/клиента
2. Запустите игру с AMD Patch for Voxy
3. Проверьте логи на наличие сообщений о применении mixin

---

**Примечание:** Данный мод патчит метод `ShaderLoader.parse()` в Voxy, добавляя защиту от некорректных значений глубины в HIZ-окклюзии на видеокартах AMD Radeon RX 500 серии.
