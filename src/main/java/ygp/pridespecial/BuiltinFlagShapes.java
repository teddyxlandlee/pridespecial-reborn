package ygp.pridespecial;

import io.github.queerbric.pride.shape.PrideFlagShape;

import java.lang.classfile.ClassBuilder;
import java.lang.classfile.ClassFile;
import java.lang.classfile.attribute.ExceptionsAttribute;
import java.lang.constant.*;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;

abstract class BuiltinFlagShapes {
    public static void loadAll() {
        SingleColorFlagShapeFactory.load();
        BlankFlagShapeFactory.load();
    }

    /// A [DirectMethodHandleDesc] to [java.lang.invoke.MethodHandles#classData(java.lang.invoke.MethodHandles.Lookup, String, Class)].
    private static final DirectMethodHandleDesc MHD_classData = ConstantDescs.ofConstantBootstrap(
            ConstantDescs.CD_MethodHandles, "classData", ConstantDescs.CD_Object
    );

    static final ClassFile ENGINE = ClassFile.of(ClassFile.StackMapsOption.DROP_STACK_MAPS);

    static ClassDesc resolveDesc(Class<?> c) {
        return ClassDesc.ofDescriptor(c.descriptorString());
    }

    static MethodTypeDesc resolveDesc(Method method) {
        return MethodTypeDesc.ofDescriptor(MethodType.methodType(
                method.getReturnType(), method.getParameterTypes()
        ).descriptorString());
    }

    static ConstantDesc classData(ClassDesc type) {
        return DynamicConstantDesc.ofNamed(MHD_classData, ConstantDescs.DEFAULT_NAME, type);
    }

    static boolean notDerivedFromObject(Method method) {
        return !switch (method.getParameterCount()) {
            // equals(Ljava/lang/Object;)Z
            case 1 -> "equals".equals(method.getName()) &&
                    method.getReturnType() == boolean.class &&
                    method.getParameterTypes()[0] == Object.class;
            case 0 -> switch (method.getName()) {
                // clone()Ljava/lang/Object;
                case "clone" -> method.getReturnType() == Object.class;
                // hashCode()I
                case "hashCode" -> method.getReturnType() == int.class;
                // toString()Ljava/lang/String;
                case "toString" -> method.getReturnType() == String.class;
                default -> false;
            };
            default -> false;
        };
    }

    static void addCloneStub(ClassBuilder cb) {
        cb.withMethod("clone", MethodTypeDesc.of(ConstantDescs.CD_Object), ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL | ClassFile.ACC_SYNTHETIC, mb -> mb
                .with(ExceptionsAttribute.ofSymbols(resolveDesc(CloneNotSupportedException.class)))
                .withCode(cob -> cob
                        .aload(0)
                        .invokespecial(ConstantDescs.CD_Object, "clone", MethodTypeDesc.of(ConstantDescs.CD_Object))
                        .areturn()
                )
        );
    }

    static boolean isSuperInterfaceSerializable() {
        return java.io.Serializable.class.isAssignableFrom(PrideFlagShape.class);
    }
}
