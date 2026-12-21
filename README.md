JAVA Url Encrypter
===================

![GitHub release (latest by date)](https://img.shields.io/github/v/release/greenscreens-io/java-encrypter?style=plastic)
![GitHub](https://img.shields.io/github/license/greenscreens-io/java-encrypter?style=plastic)

![Compile](https://github.com/greenscreens-io/java-encrypter/actions/workflows/maven.yml/badge.svg?branch=master) 

Green Screens Web 5250 Terminal URL address uses custom encryption generated at Green Screens Terminal Service to protect URL parameters such as auto sign-on data.

Java URL Encrypter is an integration library to create encrypted web terminal access URL.

**NOTE:** 
Green Screens Server uses an URL token binding to the client browser as a default.

Client binding uses 3 modes: 
 - FINGERPRINT - browser unique ID + client IP 
 - HASH - Client IP based only
 - NONE - no binding used

Client IP address is required for INGERPRINT  and HASH mode. Make sure the web server is properly configured when used behind the proxy t oget proper IP address.  

To find out the browser FID use :
 - http://GS_SERVER/terminal/fingerprint.jsp to get the browser ID. (for testing purposes)
 - Include fingerprint lib (http://localhost:9080/lite/lib/client.min.js) and provided fingerprint.js inside a web page and then call getFingerprint().

Example:

To request access URL from Java Servlet (fingerprint is optional and depends on URL sharing protection options)
   
    http://localhost:9080/ServletExample?fp=12342343   
 
----------
&copy; Green Screens Ltd. 2015. - 2027.
