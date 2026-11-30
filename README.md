
This project is the property of adjoe GmbH and is published for the sole use of entities with which adjoe has a contractual agreement.
The unauthorized redistribution of any or all parts of this project is strictly prohibited.

# Add React Native module to your project

To integrate the adjoe React Native module into your React Native project, follow these steps:

1. Install the package from npm. You can add `@v5.1.5` to install a specific version of the adjoe SDK.

```
npm install @adjoe/react-native-adjoe-sdk
```

Import the SDK from the package:

```js
import Playtime from '@adjoe/react-native-adjoe-sdk';
```

2. Open your `build.gradle` file in android folder and add the following section:

```yaml
allprojects {
    repositories {
        maven {
            url  "https://releases.adjoe.io/maven"
        }
    }
}
```

3. For iOS, install the pods:
```
cd ios && pod install
```