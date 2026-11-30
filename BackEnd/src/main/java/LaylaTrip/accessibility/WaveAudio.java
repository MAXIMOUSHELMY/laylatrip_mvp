package LaylaTrip.accessibility;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

final class WaveAudio {
    static final int REQUEST_MAX = 150_000;
    static final int RESPONSE_MAX = 2_000_000;
    private static final int FMT = 0x20746d66;
    private static final int DATA = 0x61746164;

    private WaveAudio() {}

    static boolean valid(byte[] bytes, int maximum) {
        if (bytes==null||bytes.length<44||bytes.length>maximum) return false;
        var buffer=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (buffer.getInt()!=0x46464952||buffer.getInt()!=bytes.length-8||buffer.getInt()!=0x45564157) return false;
        int bytesPerFrame=0;
        boolean hasData=false;
        while (buffer.remaining()>=8) {
            int chunk=buffer.getInt();
            long length=Integer.toUnsignedLong(buffer.getInt());
            long padded=length+(length&1);
            if (padded>buffer.remaining()) return false;
            int start=buffer.position();
            if (chunk==FMT) {
                if (bytesPerFrame!=0||length<16||Short.toUnsignedInt(buffer.getShort())!=1) return false;
                int channels=Short.toUnsignedInt(buffer.getShort());
                int rate=buffer.getInt();
                int bytesPerSecond=buffer.getInt();
                int frameSize=Short.toUnsignedInt(buffer.getShort());
                int bits=Short.toUnsignedInt(buffer.getShort());
                if (channels<1||channels>2||rate<8000||rate>48000||bits!=16||frameSize!=channels*2
                        ||bytesPerSecond!=rate*frameSize) return false;
                bytesPerFrame=frameSize;
            }
            if (chunk==DATA) {
                if (hasData||bytesPerFrame==0||length==0||length%bytesPerFrame!=0) return false;
                hasData=true;
            }
            buffer.position(start+(int)padded);
        }
        return hasData&&!buffer.hasRemaining();
    }
}
