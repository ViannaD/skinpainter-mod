@rem Gradle startup script for Windows
@setlocal
@set DIRNAME=%~dp0
@set APP_HOME=%DIRNAME%
@set CLASSPATH=%APP_HOME%\gradle\wrapper\gradle-wrapper.jar
java -cp "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
