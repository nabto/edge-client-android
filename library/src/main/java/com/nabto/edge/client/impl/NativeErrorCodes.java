package com.nabto.edge.client.impl;

import com.nabto.edge.client.jni.NabtoClientNative;

/**
 * The error codes of the native library, read through methods such that JVM unit tests can mock
 * them without loading the native library.
 */
public class NativeErrorCodes {
    public static int getOK() { return NabtoClientNative.EC_OK; }
    public static int getABORTED() { return NabtoClientNative.EC_ABORTED; }
    public static int getBAD_RESPONSE() { return NabtoClientNative.EC_BAD_RESPONSE; }
    public static int getCLOSED() { return NabtoClientNative.EC_CLOSED; }
    public static int getDNS() { return NabtoClientNative.EC_DNS; }
    public static int getEND_OF_FILE() { return NabtoClientNative.EC_EOF; }
    public static int getFORBIDDEN() { return NabtoClientNative.EC_FORBIDDEN; }
    public static int getFUTURE_NOT_RESOLVED() { return NabtoClientNative.EC_FUTURE_NOT_RESOLVED; }
    public static int getINVALID_ARGUMENT() { return NabtoClientNative.EC_INVALID_ARGUMENT; }
    public static int getINVALID_STATE() { return NabtoClientNative.EC_INVALID_STATE; }
    public static int getNOT_CONNECTED() { return NabtoClientNative.EC_NOT_CONNECTED; }
    public static int getNOT_FOUND() { return NabtoClientNative.EC_NOT_FOUND; }
    public static int getNOT_IMPLEMENTED() { return NabtoClientNative.EC_NOT_IMPLEMENTED; }
    public static int getNO_CHANNELS() { return NabtoClientNative.EC_NO_CHANNELS; }
    public static int getNO_DATA() { return NabtoClientNative.EC_NO_DATA; }
    public static int getOPERATION_IN_PROGRESS() { return NabtoClientNative.EC_OPERATION_IN_PROGRESS; }
    public static int getPARSE() { return NabtoClientNative.EC_PARSE; }
    public static int getPORT_IN_USE() { return NabtoClientNative.EC_PORT_IN_USE; }
    public static int getSTOPPED() { return NabtoClientNative.EC_STOPPED; }
    public static int getTIMEOUT() { return NabtoClientNative.EC_TIMEOUT; }
    public static int getUNKNOWN() { return NabtoClientNative.EC_UNKNOWN; }
    public static int getNONE() { return NabtoClientNative.EC_NONE; }
    public static int getNOT_ATTACHED() { return NabtoClientNative.EC_NOT_ATTACHED; }
    public static int getTOKEN_REJECTED() { return NabtoClientNative.EC_TOKEN_REJECTED; }
    public static int getCOULD_BLOCK() { return NabtoClientNative.EC_COULD_BLOCK; }
    public static int getUNAUTHORIZED() { return NabtoClientNative.EC_UNAUTHORIZED; }
    public static int getTOO_MANY_REQUESTS() { return NabtoClientNative.EC_TOO_MANY_REQUESTS; }
    public static int getUNKNOWN_PRODUCT_ID() { return NabtoClientNative.EC_UNKNOWN_PRODUCT_ID; }
    public static int getUNKNOWN_DEVICE_ID() { return NabtoClientNative.EC_UNKNOWN_DEVICE_ID; }
    public static int getUNKNOWN_SERVER_KEY() { return NabtoClientNative.EC_UNKNOWN_SERVER_KEY; }
    public static int getCONNECTION_REFUSED() { return NabtoClientNative.EC_CONNECTION_REFUSED; }
    public static int getINTERNAL_ERROR() { return NabtoClientNative.EC_INTERNAL_ERROR; }
}
