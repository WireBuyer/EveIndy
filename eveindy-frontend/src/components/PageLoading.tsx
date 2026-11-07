import { Center, Loader } from "@mantine/core";

function PageLoading() {
  return (
    <Center style={{ position: "absolute", inset: 0 }}>
      <Loader size="sm" role="status" aria-label="Loading page" />
    </Center>
  );
}

export default PageLoading;
