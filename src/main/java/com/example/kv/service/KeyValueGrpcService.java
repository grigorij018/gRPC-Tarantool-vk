package com.example.kv.service;

import com.example.kv.proto.CountRequest;
import com.example.kv.proto.CountResponse;
import com.example.kv.proto.DeleteRequest;
import com.example.kv.proto.DeleteResponse;
import com.example.kv.proto.GetRequest;
import com.example.kv.proto.GetResponse;
import com.example.kv.proto.KeyValueServiceGrpc;
import com.example.kv.proto.PutRequest;
import com.example.kv.proto.PutResponse;
import com.example.kv.proto.RangeRequest;
import com.example.kv.proto.RangeResponse;
import com.example.kv.repository.KvRepository;
import com.google.protobuf.BytesValue;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;

import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

public final class KeyValueGrpcService extends KeyValueServiceGrpc.KeyValueServiceImplBase {

    private final KvRepository repository;

    public KeyValueGrpcService(KvRepository repository) {
        this.repository = repository;
    }

    @Override
    public void put(PutRequest request, StreamObserver<PutResponse> responseObserver) {
        try {
            repository.put(request.getKey(), ProtoConverters.unwrapNullableValue(request.hasValue(), request.getValue()));
            responseObserver.onNext(PutResponse.getDefaultInstance());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            responseObserver.onError(toStatus(ex));
        }
    }

    @Override
    public void get(GetRequest request, StreamObserver<GetResponse> responseObserver) {
        try {
            Optional<byte[]> value = repository.get(request.getKey());
            GetResponse.Builder builder = GetResponse.newBuilder().setFound(value.isPresent());
            if (value.isPresent()) {
                BytesValue wrapped = ProtoConverters.wrapNullableValue(value.get());
                if (wrapped != null) {
                    builder.setValue(wrapped);
                }
            }
            responseObserver.onNext(builder.build());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            responseObserver.onError(toStatus(ex));
        }
    }

    @Override
    public void delete(DeleteRequest request, StreamObserver<DeleteResponse> responseObserver) {
        try {
            boolean deleted = repository.delete(request.getKey());
            responseObserver.onNext(DeleteResponse.newBuilder().setDeleted(deleted).build());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            responseObserver.onError(toStatus(ex));
        }
    }

    @Override
    public void range(RangeRequest request, StreamObserver<RangeResponse> responseObserver) {
        ServerCallStreamObserver<RangeResponse> serverObserver = (ServerCallStreamObserver<RangeResponse>) responseObserver;
        try {
            repository.range(request.getKeySince(), request.getKeyTo(), tuple -> {
                awaitReady(serverObserver);
                if (serverObserver.isCancelled()) {
                    throw Status.CANCELLED.asRuntimeException();
                }
                serverObserver.onNext(ProtoConverters.toRangeResponse(tuple));
            });
            if (!serverObserver.isCancelled()) {
                serverObserver.onCompleted();
            }
        } catch (Exception ex) {
            if (!serverObserver.isCancelled()) {
                serverObserver.onError(toStatus(ex));
            }
        }
    }

    @Override
    public void count(CountRequest request, StreamObserver<CountResponse> responseObserver) {
        try {
            long count = repository.count();
            responseObserver.onNext(CountResponse.newBuilder().setCount(count).build());
            responseObserver.onCompleted();
        } catch (Exception ex) {
            responseObserver.onError(toStatus(ex));
        }
    }

    private static void awaitReady(ServerCallStreamObserver<?> observer) {
        while (!observer.isReady()) {
            if (observer.isCancelled()) {
                throw Status.CANCELLED.asRuntimeException();
            }
            LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
        }
    }

    private static RuntimeException toStatus(Exception ex) {
        if (ex instanceof io.grpc.StatusRuntimeException statusRuntimeException) {
            return statusRuntimeException;
        }
        return Status.INTERNAL
                .withDescription(ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage())
                .withCause(ex)
                .asRuntimeException();
    }
}
